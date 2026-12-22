"""Ed25519 signatures for releases. Only the pinned PUBLIC key is shipped with the skill."""
import base64
import hashlib
import json
import os
from pathlib import Path

PIN = Path(__file__).resolve().parents[1] / "references" / "issuer.pub"


def canonical(obj):
    return json.dumps(obj, sort_keys=True, ensure_ascii=False, separators=(",", ":"),
                      allow_nan=False).encode("utf-8")


def sign(data, key):
    if key is not None: raise ValueError("本包只提供无签名社区登记")
    return {"record":data}


def check(envelope, required=False, fingerprint=None):
    if set(envelope) not in ({"record"}, {"record", "signature"}):
        raise ValueError("来源记录结构异常")
    data = envelope["record"]
    if "signature" in envelope:
        from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PublicKey
        from cryptography.exceptions import InvalidSignature
        raw = bytes.fromhex(PIN.read_text("ascii").strip())
        if fingerprint and hashlib.sha256(raw).hexdigest() != fingerprint.lower():
            raise ValueError("签发公钥与独立留存的指纹不符")
        try:
            Ed25519PublicKey.from_public_bytes(raw).verify(
                base64.b64decode(envelope["signature"], validate=True), canonical(data))
        except InvalidSignature as e:
            raise ValueError("签名无效，记录内容或签名与原件不符") from e
    elif required or fingerprint:
        raise ValueError("缺少作者签名")
    return data
