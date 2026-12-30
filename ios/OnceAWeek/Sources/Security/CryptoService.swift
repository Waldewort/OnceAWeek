import Foundation
import CryptoKit
import Security

struct FriendshipCodePayload: Codable, Equatable {
    var groupId: String
    var groupName: String
    var inviteToken: String
    var hostEndpoint: String
}

enum CryptoService {
    private static let codeAlphabet = Array("ABCDEFGHJKLMNPQRSTUVWXYZ23456789")

    // Standard ASN.1 DER header for 2048-bit RSA SubjectPublicKeyInfo (interoperable with Java/Android X509EncodedKeySpec)
    private static let rsa2048SPKIHeader: [UInt8] = [
        0x30, 0x82, 0x01, 0x22, 0x30, 0x0d, 0x06, 0x09,
        0x2a, 0x86, 0x48, 0x86, 0xf7, 0x0d, 0x01, 0x01,
        0x01, 0x05, 0x00, 0x03, 0x82, 0x01, 0x0f, 0x00
    ]

    static func randomBytes(count: Int = 32) -> Data {
        var bytes = [UInt8](repeating: 0, count: count)
        _ = SecRandomCopyBytes(kSecRandomDefault, count, &bytes)
        return Data(bytes)
    }

    static func generateGroupKeyBase64() -> String {
        randomBytes(count: 32).base64EncodedString()
    }

    static func generateToken(length: Int = 18) -> String {
        base64UrlEncode(randomBytes(count: length))
    }

    static func generateShortId(prefix: String = "id") -> String {
        "\(prefix)_\(generateToken(length: 10))"
    }

    static func generateDeviceId() -> String {
        "dev_" + randomBytes(count: 8).map { String(format: "%02x", $0) }.joined()
    }

    static func sha256Data(_ data: Data) -> Data {
        Data(SHA256.hash(data: data))
    }

    static func sha256Hex(_ data: Data) -> String {
        SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined()
    }

    static func generateVerificationCode(groupId: String, deviceId: String, inviteToken: String) -> String {
        let hash = Array(sha256Data(Data("\(groupId)|\(deviceId)|\(inviteToken)".utf8)))
        var out = ""
        for i in 0..<6 {
            out.append(codeAlphabet[Int(hash[i]) % codeAlphabet.count])
            if i == 2 { out.append("-") }
        }
        return out
    }

    static func generateFriendshipCode(payload: FriendshipCodePayload) -> String {
        let dict: [String: String] = [
            "g": payload.groupId,
            "n": payload.groupName,
            "t": payload.inviteToken,
            "h": payload.hostEndpoint
        ]
        let jsonData = (try? JSONSerialization.data(withJSONObject: dict)) ?? Data()
        return "OAW1-" + base64UrlEncode(jsonData)
    }

    static func buildInviteLabel(groupName: String) -> String {
        "Drücke hier, um meiner Gruppe „\(groupName)“ auf OnceAWeek beizutreten!"
    }

    static func buildInviteLink(friendshipCode: String) -> String {
        let clean = friendshipCode.trimmingCharacters(in: .whitespacesAndNewlines)
        let allowed = CharacterSet.alphanumerics.union(.init(charactersIn: "-_"))
        let encoded = clean.addingPercentEncoding(withAllowedCharacters: allowed) ?? clean
        return "onceaweek://join?code=\(encoded)"
    }

    static func buildInviteShareText(groupName: String, friendshipCode: String) -> String {
        "\(buildInviteLabel(groupName: groupName))\n\(buildInviteLink(friendshipCode: friendshipCode))"
    }

    static func extractFriendshipCode(from raw: String) -> String? {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        let decoded = trimmed.contains("%") ? (trimmed.removingPercentEncoding ?? trimmed) : trimmed
        guard let regex = try? NSRegularExpression(pattern: "OAW1-[A-Za-z0-9_-]+"),
              let match = regex.firstMatch(in: decoded, range: NSRange(decoded.startIndex..., in: decoded)),
              let range = Range(match.range, in: decoded) else {
            return nil
        }
        return String(decoded[range])
    }

    static func parseFriendshipCode(_ raw: String) -> FriendshipCodePayload? {
        guard let code = extractFriendshipCode(from: raw),
              let body = base64UrlDecode(String(code.dropFirst(5))),
              let obj = (try? JSONSerialization.jsonObject(with: body)) as? [String: Any],
              let gid = obj["g"] as? String, !gid.isEmpty,
              let token = obj["t"] as? String, !token.isEmpty else {
            return nil
        }
        let name = (obj["n"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "Neue Gruppe"
        let host = obj["h"] as? String ?? ""
        return FriendshipCodePayload(groupId: gid, groupName: name, inviteToken: token, hostEndpoint: host)
    }

    // MARK: - RSA-2048 OAEP-SHA256 (interoperable with Java/Android X.509 SPKI & PKCS#1)

    static func generateRsaKeyPairBase64() -> (publicKey: String, privateKey: String) {
        let attrs: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeRSA,
            kSecAttrKeySizeInBits as String: 2048
        ]
        var error: Unmanaged<CFError>?
        guard let privKey = SecKeyCreateRandomKey(attrs as CFDictionary, &error),
              let pubKey = SecKeyCopyPublicKey(privKey),
              let pubRaw = SecKeyCopyExternalRepresentation(pubKey, &error) as Data?,
              let privRaw = SecKeyCopyExternalRepresentation(privKey, &error) as Data? else {
            return ("", "")
        }
        let spkiPub = wrapPkcs1AsSpki(pubRaw)
        return (spkiPub.base64EncodedString(), privRaw.base64EncodedString())
    }

    static func encryptWithPublicKey(_ plain: Data, publicKeyBase64: String) -> String? {
        guard let rawBytes = Data(base64Encoded: publicKeyBase64) else { return nil }
        let pkcs1 = stripSpkiHeaderIfNeeded(rawBytes)
        let attrs: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeRSA,
            kSecAttrKeyClass as String: kSecAttrKeyClassPublic,
            kSecAttrKeySizeInBits as String: 2048
        ]
        var error: Unmanaged<CFError>?
        guard let secKey = SecKeyCreateWithData(pkcs1 as CFData, attrs as CFDictionary, &error),
              let encrypted = SecKeyCreateEncryptedData(secKey, .rsaEncryptionOAEPSHA256, plain as CFData, &error) as Data? else {
            return nil
        }
        return encrypted.base64EncodedString()
    }

    static func decryptWithPrivateKey(_ encryptedBase64: String, privateKeyBase64: String) -> Data? {
        guard let cipherData = Data(base64Encoded: encryptedBase64),
              let privBytes = Data(base64Encoded: privateKeyBase64) else { return nil }
        let attrs: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeRSA,
            kSecAttrKeyClass as String: kSecAttrKeyClassPrivate,
            kSecAttrKeySizeInBits as String: 2048
        ]
        var error: Unmanaged<CFError>?
        guard let secKey = SecKeyCreateWithData(privBytes as CFData, attrs as CFDictionary, &error),
              let decrypted = SecKeyCreateDecryptedData(secKey, .rsaEncryptionOAEPSHA256, cipherData as CFData, &error) as Data? else {
            return nil
        }
        return decrypted
    }

    // MARK: - AES-256-GCM ([12-byte nonce][ciphertext][16-byte tag] -> identical to Android!)

    static func encryptAesGcm(_ plain: Data, keyBase64: String) throws -> Data {
        guard let keyData = Data(base64Encoded: keyBase64) else {
            throw NSError(domain: "CryptoService", code: 1, userInfo: [NSLocalizedDescriptionKey: "Ungültiger Schlüssel"])
        }
        let key = SymmetricKey(data: keyData)
        let sealed = try AES.GCM.seal(plain, using: key)
        guard let combined = sealed.combined else {
            throw NSError(domain: "CryptoService", code: 2, userInfo: [NSLocalizedDescriptionKey: "Verschlüsselung fehlgeschlagen"])
        }
        return combined
    }

    static func decryptAesGcm(_ payload: Data, keyBase64: String) throws -> Data {
        guard let keyData = Data(base64Encoded: keyBase64) else {
            throw NSError(domain: "CryptoService", code: 3, userInfo: [NSLocalizedDescriptionKey: "Ungültiger Schlüssel"])
        }
        let key = SymmetricKey(data: keyData)
        let box = try AES.GCM.SealedBox(combined: payload)
        return try AES.GCM.open(box, using: key)
    }

    // MARK: - HMAC-SHA256 & constant-time compare

    static func computeHmacHex(_ message: String, keyBase64: String) -> String {
        guard let keyData = Data(base64Encoded: keyBase64) else { return "" }
        let key = SymmetricKey(data: keyData)
        let mac = HMAC<SHA256>.authenticationCode(for: Data(message.utf8), using: key)
        return mac.map { String(format: "%02x", $0) }.joined()
    }

    static func constantTimeEquals(_ a: String, _ b: String) -> Bool {
        let ab = Array(a.utf8)
        let bb = Array(b.utf8)
        guard ab.count == bb.count else { return false }
        var diff: UInt8 = 0
        for i in 0..<ab.count { diff |= ab[i] ^ bb[i] }
        return diff == 0
    }

    // MARK: - Endpoint validation

    static func normalizeHostPort(_ raw: String, defaultPort: Int = 8421) -> String {
        var s = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        if s.hasPrefix("http://") { s = String(s.dropFirst(7)) }
        if s.hasPrefix("https://") { s = String(s.dropFirst(8)) }
        if let slash = s.firstIndex(of: "/") { s = String(s[..<slash]) }
        return s.contains(":") ? s : "\(s):\(defaultPort)"
    }

    static func isValidHostPort(_ raw: String) -> Bool {
        let cleaned = normalizeHostPort(raw)
        let parts = cleaned.split(separator: ":")
        guard parts.count == 2, let port = Int(parts[1]), (1...65535).contains(port) else { return false }
        let host = String(parts[0])
        return !host.isEmpty && host.range(of: "^[a-zA-Z0-9._-]+$", options: .regularExpression) != nil
    }

    // MARK: - Helpers

    private static func base64UrlEncode(_ data: Data) -> String {
        data.base64EncodedString()
            .replacingOccurrences(of: "+", with: "-")
            .replacingOccurrences(of: "/", with: "_")
            .replacingOccurrences(of: "=", with: "")
    }

    private static func base64UrlDecode(_ raw: String) -> Data? {
        var s = raw.replacingOccurrences(of: "-", with: "+").replacingOccurrences(of: "_", with: "/")
        let rem = s.count % 4
        if rem > 0 { s.append(String(repeating: "=", count: 4 - rem)) }
        return Data(base64Encoded: s)
    }

    private static func wrapPkcs1AsSpki(_ pkcs1: Data) -> Data {
        if pkcs1.count == 294 && pkcs1.starts(with: [0x30, 0x82]) { return pkcs1 }
        return Data(rsa2048SPKIHeader) + pkcs1
    }

    private static func stripSpkiHeaderIfNeeded(_ der: Data) -> Data {
        if der.count > rsa2048SPKIHeader.count && der.starts(with: [0x30, 0x82, 0x01, 0x22]) {
            return der.subdata(in: rsa2048SPKIHeader.count..<der.count)
        }
        return der
    }
}
