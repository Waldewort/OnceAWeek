import Foundation

final class LocalPeerSyncClient {
    private let session: URLSession = {
        let cfg = URLSessionConfiguration.ephemeral
        cfg.timeoutIntervalForRequest = 10
        cfg.timeoutIntervalForResource = 25
        return URLSession(configuration: cfg)
    }()

    func sendJoinRequest(
        hostPort: String,
        groupId: String,
        inviteToken: String,
        myDeviceId: String,
        displayName: String,
        avatarEmoji: String,
        publicKeyBase64: String,
        myPort: Int
    ) async throws -> String {
        let normalized = CryptoService.normalizeHostPort(hostPort)
        guard let url = URL(string: "http://\(normalized)/api/v1/join-request") else {
            throw URLError(.badURL)
        }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue("application/json; charset=utf-8", forHTTPHeaderField: "Content-Type")
        let body: [String: Any] = [
            "groupId": groupId,
            "inviteToken": inviteToken,
            "deviceId": myDeviceId,
            "displayName": displayName,
            "avatarEmoji": avatarEmoji,
            "publicKeyBase64": publicKeyBase64,
            "port": myPort
        ]
        req.httpBody = try JSONSerialization.data(withJSONObject: body)
        let (data, resp) = try await session.data(for: req)
        guard let http = resp as? HTTPURLResponse, (200...299).contains(http.statusCode),
              let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
            throw URLError(.badServerResponse)
        }
        return json["verificationCode"] as? String ?? ""
    }

    func syncGroup(group: GroupItem, profile: UserProfile, endpoints: [PeerEndpoint], localSnapshot: GroupSnapshot, storage: LocalStorageStore) async -> (reachable: Int, mergedSnapshot: GroupSnapshot?) {
        var reachable = 0
        var lastMerged: GroupSnapshot?

        for ep in endpoints {
            let host = CryptoService.normalizeHostPort(ep.hostPort)
            let path = "/api/v1/sync/\(group.id)"
            guard let url = URL(string: "http://\(host)\(path)") else { continue }
            do {
                // 1. Signed GET snapshot
                let getTs = DateUtils.nowMillis()
                let getSig = CryptoService.computeHmacHex("GET|\(path)|\(getTs)|\(profile.deviceId)", keyBase64: group.groupKeyBase64)
                var getReq = URLRequest(url: url)
                getReq.setValue(profile.deviceId, forHTTPHeaderField: "X-OAW-Device")
                getReq.setValue("\(getTs)", forHTTPHeaderField: "X-OAW-Timestamp")
                getReq.setValue(getSig, forHTTPHeaderField: "X-OAW-Sig")
                let (remoteEnc, getResp) = try await session.data(for: getReq)
                guard let httpGet = getResp as? HTTPURLResponse, (200...299).contains(httpGet.statusCode) else { continue }
                let remotePlain = try CryptoService.decryptAesGcm(remoteEnc, keyBase64: group.groupKeyBase64)
                let remote = try JSONDecoder().decode(GroupSnapshot.self, from: remotePlain)
                lastMerged = remote

                // 2. Download missing encrypted media files
                for post in remote.posts {
                    try? await downloadMediaIfMissing(host: host, group: group, myDeviceId: profile.deviceId, fileName: post.mediaFileName, isThumb: false, storage: storage)
                    if let thumb = post.thumbFileName {
                        try? await downloadMediaIfMissing(host: host, group: group, myDeviceId: profile.deviceId, fileName: thumb, isThumb: true, storage: storage)
                    }
                }

                // 3. Push encrypted local snapshot back
                let pushPlain = try JSONEncoder().encode(localSnapshot)
                let pushEnc = try CryptoService.encryptAesGcm(pushPlain, keyBase64: group.groupKeyBase64)
                let postTs = DateUtils.nowMillis()
                let postSig = CryptoService.computeHmacHex("POST|\(path)|\(postTs)|\(profile.deviceId)", keyBase64: group.groupKeyBase64)
                var pushReq = URLRequest(url: url)
                pushReq.httpMethod = "POST"
                pushReq.setValue("application/octet-stream", forHTTPHeaderField: "Content-Type")
                pushReq.setValue(profile.deviceId, forHTTPHeaderField: "X-OAW-Device")
                pushReq.setValue("\(postTs)", forHTTPHeaderField: "X-OAW-Timestamp")
                pushReq.setValue(postSig, forHTTPHeaderField: "X-OAW-Sig")
                pushReq.httpBody = pushEnc
                _ = try? await session.data(for: pushReq)

                // 4. Push local media missing remotely
                let remoteHashes = Set(remote.posts.map(\.contentSha256))
                for post in localSnapshot.posts where !remoteHashes.contains(post.contentSha256) {
                    try? await uploadMediaIfPresent(host: host, group: group, myDeviceId: profile.deviceId, fileName: post.mediaFileName, mediaType: post.mediaType, isThumb: false, storage: storage)
                    if let thumb = post.thumbFileName {
                        try? await uploadMediaIfPresent(host: host, group: group, myDeviceId: profile.deviceId, fileName: thumb, mediaType: post.mediaType, isThumb: true, storage: storage)
                    }
                }
                reachable += 1
            } catch {
                continue
            }
        }
        return (reachable, lastMerged)
    }

    private func downloadMediaIfMissing(host: String, group: GroupItem, myDeviceId: String, fileName: String, isThumb: Bool, storage: LocalStorageStore) async throws {
        if storage.resolveAnyMedia(fileName: fileName) != nil { return }
        let path = "/api/v1/media/\(group.id)/\(fileName)"
        guard let url = URL(string: "http://\(host)\(path)") else { return }
        let ts = DateUtils.nowMillis()
        let sig = CryptoService.computeHmacHex("GET|\(path)|\(ts)|\(myDeviceId)", keyBase64: group.groupKeyBase64)
        var req = URLRequest(url: url)
        req.setValue(myDeviceId, forHTTPHeaderField: "X-OAW-Device")
        req.setValue("\(ts)", forHTTPHeaderField: "X-OAW-Timestamp")
        req.setValue(sig, forHTTPHeaderField: "X-OAW-Sig")
        let (enc, resp) = try await session.data(for: req)
        guard let http = resp as? HTTPURLResponse, (200...299).contains(http.statusCode) else { return }
        let plain = try CryptoService.decryptAesGcm(enc, keyBase64: group.groupKeyBase64)
        storage.saveMediaBytes(plain, fileName: fileName, isThumb: isThumb)
    }

    private func uploadMediaIfPresent(host: String, group: GroupItem, myDeviceId: String, fileName: String, mediaType: String, isThumb: Bool, storage: LocalStorageStore) async throws {
        guard let fileUrl = storage.resolveAnyMedia(fileName: fileName),
              let raw = try? Data(contentsOf: fileUrl) else { return }
        let path = "/api/v1/media/\(group.id)/\(fileName)"
        guard let url = URL(string: "http://\(host)\(path)") else { return }
        let enc = try CryptoService.encryptAesGcm(raw, keyBase64: group.groupKeyBase64)
        let ts = DateUtils.nowMillis()
        let sig = CryptoService.computeHmacHex("POST|\(path)|\(ts)|\(myDeviceId)", keyBase64: group.groupKeyBase64)
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue("application/octet-stream", forHTTPHeaderField: "Content-Type")
        req.setValue(myDeviceId, forHTTPHeaderField: "X-OAW-Device")
        req.setValue("\(ts)", forHTTPHeaderField: "X-OAW-Timestamp")
        req.setValue(sig, forHTTPHeaderField: "X-OAW-Sig")
        req.setValue(mediaType, forHTTPHeaderField: "X-OAW-Media-Type")
        if isThumb { req.setValue("1", forHTTPHeaderField: "X-OAW-Thumb") }
        req.httpBody = enc
        _ = try? await session.data(for: req)
    }
}
