#!/usr/bin/env python3
"""v52 imzalı iOS sürümü için App Store Connect API ile dağıtım sertifikası ve App Store profili hazırlar.

Sabit dağıtım anahtarı (SIGN_DIST_KEY, RSA PEM) kullanılır: Apple'da bu anahtarın açık anahtarına sahip geçerli bir
Apple Distribution sertifikası varsa o kullanılır, yoksa anahtardan CSR üretilip yeni sertifika istenir. Ardından
paket kimliği için bu sertifikayı içeren geçerli bir IOS_APP_STORE profili bulunur ya da oluşturulur.

Kullanım: asc_signing.py <çıkış klasörü>
Ortam: ASC_KEY_ID, ASC_ISSUER_ID, ASC_KEY_PATH (.p8), DIST_KEY_PATH (RSA PEM), BUNDLE_ID
v66: DG_APPLE_PACKS=true iken dil paketi eklentisi (EXT_BUNDLE_ID) için de profil hazırlanır (extension.mobileprovision,
EXT_PROFILE_UUID, EXT_PROFILE_NAME). Eklentinin paket kimliği yoksa oluşturulur ve ikisinde App Groups açılır; ama uygulama
grubunu (group.com.karapp.drawguidance) kimliklere bağlamak API'de yok, bir kez geliştirici sitesinden yapılmalıdır.

Çıktı: <çıkış>/dist.cer (DER), <çıkış>/profile.mobileprovision, <çıkış>/profile.env (PROFILE_UUID, PROFILE_NAME)
"""
import base64
import json
import os
import re
import subprocess
import sys
import time
import urllib.error
import urllib.request

import jwt  # PyJWT
from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.x509.oid import NameOID

API = "https://api.appstoreconnect.apple.com/v1"
OUT = sys.argv[1]
KEY_ID, ISSUER = os.environ["ASC_KEY_ID"], os.environ["ASC_ISSUER_ID"]
BUNDLE = os.environ.get("BUNDLE_ID", "com.karapp.drawguidance")
PROFILE_NAME = "DrawGuidance App Store (CI)"
APPLE_PACKS = os.environ.get("DG_APPLE_PACKS") == "true"
EXT_BUNDLE = os.environ.get("EXT_BUNDLE_ID", "com.karapp.drawguidance.langpacks")
APP_GROUP = "group.com.karapp.drawguidance"
MISSING = []


def token():
    key = open(os.environ["ASC_KEY_PATH"]).read()
    now = int(time.time())
    return jwt.encode({"iss": ISSUER, "iat": now, "exp": now + 1100, "aud": "appstoreconnect-v1"}, key,
                      algorithm="ES256", headers={"kid": KEY_ID, "typ": "JWT"})


def call(method, path, body=None):
    req = urllib.request.Request(API + path if path.startswith("/") else path, method=method,
                                 data=json.dumps(body).encode() if body else None,
                                 headers={"Authorization": "Bearer " + token(), "Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req) as r:
            data = r.read()
            return json.loads(data) if data else {}
    except urllib.error.HTTPError as e:
        detail = e.read().decode(errors="replace")
        raise SystemExit(f"App Store Connect {method} {path}: {e.code} {detail[:800]}")


def main():
    os.makedirs(OUT, exist_ok=True)
    priv = serialization.load_pem_private_key(open(os.environ["DIST_KEY_PATH"], "rb").read(), password=None)
    pub = priv.public_key().public_bytes(serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo)

    # 1) Bu anahtara ait geçerli dağıtım sertifikası
    cert_id, cert_der = None, None
    certs = call("GET", "/certificates?filter[certificateType]=DISTRIBUTION,IOS_DISTRIBUTION&limit=200")
    for c in certs.get("data", []):
        der = base64.b64decode(c["attributes"]["certificateContent"])
        cert = x509.load_der_x509_certificate(der)
        if cert.public_key().public_bytes(serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo) == pub:
            cert_id, cert_der = c["id"], der
            print("Var olan dağıtım sertifikası kullanılıyor:", c["attributes"].get("serialNumber"))
            break
    if cert_id is None:
        csr = (x509.CertificateSigningRequestBuilder()
               .subject_name(x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "DrawGuidance CI"),
                                        x509.NameAttribute(NameOID.COUNTRY_NAME, "TR")]))
               .sign(priv, hashes.SHA256()))
        pem = csr.public_bytes(serialization.Encoding.PEM).decode()
        res = call("POST", "/certificates", {"data": {"type": "certificates", "attributes": {
            "certificateType": "DISTRIBUTION", "csrContent": pem}}})
        cert_id = res["data"]["id"]
        cert_der = base64.b64decode(res["data"]["attributes"]["certificateContent"])
        print("Yeni dağıtım sertifikası oluşturuldu:", res["data"]["attributes"].get("serialNumber"))
    open(os.path.join(OUT, "dist.cer"), "wb").write(cert_der)

    app = bundle_id(BUNDLE)
    if app is None:
        raise SystemExit(f"{BUNDLE} paket kimliği Apple hesabında yok")
    lines = profile(app, cert_id, PROFILE_NAME, "profile", "PROFILE")
    if APPLE_PACKS:
        ext = bundle_id(EXT_BUNDLE) or call("POST", "/bundleIds", {"data": {"type": "bundleIds", "attributes": {
            "identifier": EXT_BUNDLE, "name": "DrawGuidance dil paketleri", "platform": "IOS"}}})["data"]
        if any([app_groups(app), app_groups(ext)]):
            raise SystemExit(f"App Groups yeni açıldı: developer.apple.com > Identifiers'ta {APP_GROUP} grubunu {BUNDLE} ve {EXT_BUNDLE} "
                             "kimliklerine bağlayıp işi yeniden çalıştırın")
        lines += profile(ext, cert_id, PROFILE_NAME + " dil paketleri", "extension", "EXT_PROFILE")
        if MISSING:
            raise SystemExit(f"{APP_GROUP} şu kimliklere bağlı değil: {', '.join(MISSING)}. developer.apple.com > Identifiers > kimlik > "
                             "App Groups > Edit > grubu işaretle > Continue > Save")
    with open(os.path.join(OUT, "profile.env"), "w") as f:
        f.write(lines)


def bundle_id(identifier):
    ids = call("GET", f"/bundleIds?filter[identifier]={identifier}&limit=20")
    return next((b for b in ids.get("data", []) if b["attributes"]["identifier"] == identifier), None)


def app_groups(bundle):
    """App Groups yetkisi kapalıysa açar; yeni açıldıysa True."""
    caps = call("GET", f"/bundleIds/{bundle['id']}/bundleIdCapabilities")
    if any(c["attributes"]["capabilityType"] == "APP_GROUPS" for c in caps.get("data", [])):
        return False
    call("POST", "/bundleIdCapabilities", {"data": {"type": "bundleIdCapabilities", "attributes": {"capabilityType": "APP_GROUPS", "settings": []},
         "relationships": {"bundleId": {"data": {"type": "bundleIds", "id": bundle["id"]}}}}})
    return True


def profile(bundle, cert_id, name, file, prefix):
    """Bu sertifikayı (ve gerekiyorsa uygulama grubunu) içeren geçerli App Store profili; yoksa eskiyi silip yenisi."""
    profiles = call("GET", f"/bundleIds/{bundle['id']}/profiles?limit=200")
    chosen = None
    for p in profiles.get("data", []):
        a = p["attributes"]
        if a.get("profileType") != "IOS_APP_STORE" or a.get("name") != name:
            continue
        rel = call("GET", f"/profiles/{p['id']}/certificates?limit=50")
        has_cert = any(c["id"] == cert_id for c in rel.get("data", []))
        has_group = not APPLE_PACKS or APP_GROUP.encode() in base64.b64decode(a.get("profileContent") or "")
        if a.get("profileState") == "ACTIVE" and has_cert and has_group:
            chosen = p
            break
        call("DELETE", f"/profiles/{p['id']}")
    if chosen is None:
        res = call("POST", "/profiles", {"data": {"type": "profiles",
            "attributes": {"name": name, "profileType": "IOS_APP_STORE"},
            "relationships": {"bundleId": {"data": {"type": "bundleIds", "id": bundle["id"]}},
                              "certificates": {"data": [{"type": "certificates", "id": cert_id}]}}}})
        chosen = res["data"]
        print("Yeni App Store profili oluşturuldu:", name)
    else:
        print("Var olan App Store profili kullanılıyor:", name)
    a = chosen["attributes"]
    content = base64.b64decode(a["profileContent"])
    groups = re.search(rb"<key>com.apple.security.application-groups</key>\s*<array>(.*?)</array>", content, re.S)
    print("  uygulama grupları:", re.findall(r"<string>(.*?)</string>", groups[1].decode()) if groups else "yetki yok")
    if APPLE_PACKS and APP_GROUP.encode() not in content:
        MISSING.append(bundle["attributes"]["identifier"])
    open(os.path.join(OUT, file + ".mobileprovision"), "wb").write(content)
    return f"{prefix}_UUID={a['uuid']}\n{prefix}_NAME={a['name']}\n"


if __name__ == "__main__":
    main()
