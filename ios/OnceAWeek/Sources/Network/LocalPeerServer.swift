import Foundation
import Network
import Darwin

final class LocalPeerServer {
    private var listener: NWListener?
    private let queue = DispatchQueue(label: "com.onceaweek.peer-server", qos: .utility)
    private weak var store: OnceAWeekStore?

    private(set) var isRunning = false
    private(set) var activePort: Int = 8421

    init(store: OnceAWeekStore) {
        self.store = store
    }

    func start(preferredPort: Int = 8421) {
        stop()
        for offset in 0...5 {
            let portVal = UInt16(preferredPort + offset)
            guard let nwPort = NWEndpoint.Port(rawValue: portVal) else { continue }
            do {
                let params = NWParameters.tcp
                params.allowLocalEndpointReuse = true
                let l = try NWListener(using: params, on: nwPort)
                l.newConnectionHandler = { [weak self] conn in
                    self?.handleConnection(conn)
                }
                l.start(queue: queue)
                listener = l
                activePort = Int(portVal)
                isRunning = true
                return
            } catch {
                continue
            }
        }
        isRunning = false
    }

    func stop() {
        listener?.cancel()
        listener = nil
        isRunning = false
    }

    private func handleConnection(_ connection: NWConnection) {
        connection.start(queue: queue)
        receiveRequest(on: connection, buffer: Data())
    }

    private func receiveRequest(on connection: NWConnection, buffer: Data) {
        connection.receive(minimumIncompleteLength: 1, maximumLength: 65_536) { [weak self] data, _, isComplete, error in
            guard let self else { connection.cancel(); return }
            if error != nil { connection.cancel(); return }
            var next = buffer
            if let data { next.append(data) }

            let separator = Data("\r\n\r\n".utf8)
            if let headerRange = next.range(of: separator) {
                let headerData = next.subdata(in: 0..<headerRange.lowerBound)
                let bodyStart = headerRange.upperBound
                let headerString = String(data: headerData, encoding: .isoLatin1) ?? ""
                let lines = headerString.components(separatedBy: "\r\n").filter { !$0.isEmpty }
                var headers: [String: String] = [:]
                for line in lines.dropFirst() {
                    if let idx = line.firstIndex(of: ":") {
                        let k = line[..<idx].trimmingCharacters(in: .whitespaces).lowercased()
                        let v = line[line.index(after: idx)...].trimmingCharacters(in: .whitespaces)
                        headers[k] = v
                    }
                }
                let contentLength = Int(headers["content-length"] ?? "0") ?? 0
                let receivedBodyCount = next.count - bodyStart
                if receivedBodyCount >= contentLength || isComplete {
                    let body = next.subdata(in: bodyStart..<min(next.count, bodyStart + contentLength))
                    let reqLine = (lines.first ?? "").components(separatedBy: " ")
                    let method = reqLine.first?.uppercased() ?? "GET"
                    let path = reqLine.count > 1 ? reqLine[1].components(separatedBy: "?").first ?? "/" : "/"
                    let remoteIp: String? = {
                        if case let .hostPort(host, _) = connection.endpoint {
                            return "\(host)"
                        }
                        return nil
                    }()
                    Task { @MainActor [weak self] in
                        let response = self?.route(method: method, path: path, headers: headers, body: body, remoteIp: remoteIp)
                            ?? Self.jsonResponse(500, ["error": "server_unavailable"])
                        connection.send(content: response, completion: .contentProcessed { _ in
                            connection.cancel()
                        })
                    }
                    return
                }
            }
            if isComplete { connection.cancel() }
            else { self.receiveRequest(on: connection, buffer: next) }
        }
    }

    @MainActor
    private func route(method: String, path: String, headers: [String: String], body: Data, remoteIp: String?) -> Data {
        guard let store else { return Self.jsonResponse(500, ["error": "unavailable"]) }

        if method == "GET" && path == "/api/v1/health" {
            return Self.jsonResponse(200, [
                "status": "ok",
                "app": "OnceAWeek",
                "platform": "ios",
                "protocolVersion": SyncSchedule.protocolVersion,
                "syncIntervalMin": SyncSchedule.intervalMinutes,
                "syncIntervalSec": 60,
                "syncMode": "every_minute",
                "syncSlots": SyncSchedule.slotsSeconds,
                "nextSyncAt": SyncSchedule.nextSlotEpochMillis(),
                "deviceName": store.profile?.displayName ?? "iPhone",
                "port": activePort
            ])
        }

        if method == "POST" && path == "/api/v1/join-request" {
            guard let json = (try? JSONSerialization.jsonObject(with: body)) as? [String: Any],
                  let groupId = json["groupId"] as? String,
                  let inviteToken = json["inviteToken"] as? String,
                  let deviceId = json["deviceId"] as? String,
                  let displayName = json["displayName"] as? String,
                  let publicKey = json["publicKeyBase64"] as? String else {
                return Self.jsonResponse(400, ["error": "invalid_request"])
            }
            let emoji = (json["avatarEmoji"] as? String) ?? "🙂"
            let claimedPort = (json["port"] as? Int) ?? 8421
            let endpoint = remoteIp.map { "\($0):\(claimedPort)" }
            guard let group = store.groups.first(where: { $0.id == groupId }),
                  !group.groupKeyBase64.isEmpty,
                  CryptoService.constantTimeEquals(group.inviteToken, inviteToken) else {
                return Self.jsonResponse(403, ["error": "forbidden"])
            }
            let member = store.registerIncomingJoinRequest(
                groupId: groupId,
                deviceId: deviceId,
                displayName: displayName,
                avatarEmoji: emoji,
                publicKeyBase64: publicKey,
                endpoint: endpoint
            )
            return Self.jsonResponse(200, [
                "status": member.role,
                "verificationCode": member.verificationCode ?? "",
                "groupName": group.name
            ])
        }

        if method == "POST" && path == "/api/v1/join-status" {
            guard let json = (try? JSONSerialization.jsonObject(with: body)) as? [String: Any],
                  let groupId = json["groupId"] as? String,
                  let inviteToken = json["inviteToken"] as? String,
                  let deviceId = json["deviceId"] as? String,
                  let group = store.groups.first(where: { $0.id == groupId }),
                  CryptoService.constantTimeEquals(group.inviteToken, inviteToken),
                  let member = store.members.first(where: { $0.groupId == groupId && $0.deviceId == deviceId }) else {
                return Self.jsonResponse(403, ["error": "forbidden"])
            }
            var resp: [String: Any] = [
                "status": member.role,
                "groupName": group.name,
                "description": group.description,
                "coverEmoji": group.coverEmoji,
                "scheduleDaysCsv": group.scheduleDaysCsv,
                "scheduleHour": group.scheduleHour,
                "scheduleMinute": group.scheduleMinute,
                "requireAllApprovals": group.requireAllApprovals
            ]
            if member.role == MemberRole.active,
               let encKey = CryptoService.encryptWithPublicKey(Data(group.groupKeyBase64.utf8), publicKeyBase64: member.publicKeyBase64) {
                resp["encryptedGroupKey"] = encKey
            }
            return Self.jsonResponse(200, resp)
        }

        if path.hasPrefix("/api/v1/sync/") {
            let groupId = String(path.dropFirst("/api/v1/sync/".count)).components(separatedBy: "/").first ?? ""
            guard let groupKey = store.verifyAuthorizedMember(groupId: groupId, headers: headers, method: method, path: "/api/v1/sync/\(groupId)") else {
                return Self.jsonResponse(403, ["error": "unauthorized"])
            }
            if method == "GET" {
                let snapshot = store.snapshot(for: groupId)
                guard let json = try? JSONEncoder().encode(snapshot),
                      let enc = try? CryptoService.encryptAesGcm(json, keyBase64: groupKey) else {
                    return Self.jsonResponse(500, ["error": "encrypt_failed"])
                }
                return Self.bytesResponse(200, contentType: "application/octet-stream", data: enc)
            } else if method == "POST" {
                guard let plain = try? CryptoService.decryptAesGcm(body, keyBase64: groupKey),
                      let snapshot = try? JSONDecoder().decode(GroupSnapshot.self, from: plain) else {
                    return Self.jsonResponse(400, ["error": "decrypt_failed"])
                }
                store.mergeSnapshot(snapshot, groupId: groupId)
                return Self.jsonResponse(200, ["status": "merged"])
            }
        }

        if path.hasPrefix("/api/v1/media/") {
            let parts = String(path.dropFirst("/api/v1/media/".count)).split(separator: "/", maxSplits: 1).map(String.init)
            guard parts.count == 2 else { return Self.jsonResponse(400, ["error": "invalid_path"]) }
            let groupId = parts[0]
            let fileName = parts[1]
            let signPath = "/api/v1/media/\(groupId)/\(fileName)"
            guard let groupKey = store.verifyAuthorizedMember(groupId: groupId, headers: headers, method: method, path: signPath) else {
                return Self.jsonResponse(403, ["error": "unauthorized"])
            }
            if method == "GET" {
                guard let url = store.storage.resolveAnyMedia(fileName: fileName),
                      let raw = try? Data(contentsOf: url),
                      let enc = try? CryptoService.encryptAesGcm(raw, keyBase64: groupKey) else {
                    return Self.jsonResponse(404, ["error": "not_found"])
                }
                return Self.bytesResponse(200, contentType: "application/octet-stream", data: enc)
            } else if method == "POST" {
                let isThumb = headers["x-oaw-thumb"] == "1"
                guard let plain = try? CryptoService.decryptAesGcm(body, keyBase64: groupKey) else {
                    return Self.jsonResponse(400, ["error": "decrypt_failed"])
                }
                store.storage.saveMediaBytes(plain, fileName: fileName, isThumb: isThumb)
                return Self.jsonResponse(200, ["status": "saved"])
            }
        }

        return Self.jsonResponse(404, ["error": "not_found"])
    }

    private static func jsonResponse(_ status: Int, _ dict: [String: Any]) -> Data {
        let data = (try? JSONSerialization.data(withJSONObject: dict)) ?? Data("{}".utf8)
        return bytesResponse(status, contentType: "application/json; charset=utf-8", data: data)
    }

    private static func bytesResponse(_ status: Int, contentType: String, data: Data) -> Data {
        let reason: String
        switch status {
        case 200: reason = "OK"
        case 400: reason = "Bad Request"
        case 403: reason = "Forbidden"
        case 404: reason = "Not Found"
        default: reason = "Error"
        }
        let header = "HTTP/1.1 \(status) \(reason)\r\nContent-Type: \(contentType)\r\nContent-Length: \(data.count)\r\nConnection: close\r\n\r\n"
        var out = Data(header.utf8)
        out.append(data)
        return out
    }

    static func primaryLocalIpAddress() -> String? {
        var address: String?
        var ifaddr: UnsafeMutablePointer<ifaddrs>?
        guard getifaddrs(&ifaddr) == 0, let firstAddr = ifaddr else { return nil }
        defer { freeifaddrs(ifaddr) }
        for ptr in sequence(first: firstAddr, next: { $0.pointee.ifa_next }) {
            let flags = Int32(ptr.pointee.ifa_flags)
            let addr = ptr.pointee.ifa_addr.pointee
            if (flags & (IFF_UP | IFF_RUNNING | IFF_LOOPBACK)) == (IFF_UP | IFF_RUNNING),
               addr.sa_family == UInt8(AF_INET) {
                var hostname = [CChar](repeating: 0, count: Int(NI_MAXHOST))
                if getnameinfo(ptr.pointee.ifa_addr, socklen_t(addr.sa_len), &hostname, socklen_t(hostname.count), nil, 0, NI_NUMERICHOST) == 0 {
                    let ip = String(cString: hostname)
                    let name = String(cString: ptr.pointee.ifa_name)
                    if name == "en0" { return ip }
                    if address == nil && !ip.hasPrefix("169.254.") { address = ip }
                }
            }
        }
        return address
    }
}
