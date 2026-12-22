"""Mark a clean staged delivery, or verify it offline. No changes to live saves."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import shutil
import stat
from tempfile import TemporaryDirectory
from uuid import uuid4
from zipfile import BadZipFile, ZipFile, ZIP_DEFLATED

import re
import types

SKILL = Path(__file__).resolve().parents[1]
BASELINE = "ab7f5457afa79771c31932d59cca266fd42656ab0d41a71153939cdc6920ea13"

def selfcheck():
    manifest = SKILL / "integrity.json"
    if not manifest.is_file() or manifest.is_symlink() or manifest.stat().st_size > 1048576:
        raise ValueError("缺少原版文件清单")
    raw = manifest.read_bytes()
    if hashlib.sha256(raw).hexdigest() != BASELINE:
        raise ValueError("完整性清单与本版不符")
    trusted = json.loads(raw)
    source = {}
    for rel, expected in trusted.items():
        p = SKILL / rel
        if not p.is_file() or p.is_symlink() or not p.resolve().is_relative_to(SKILL):
            raise ValueError("缺少或替换了发布文件 " + rel)
        buf = p.read_bytes()
        if rel == "scripts/provenance.py":
            buf = buf.replace(('BASELINE = "' + BASELINE + '"').encode(), b'BASELINE = "' + b'0'*64 + b'"', 1)
        if hashlib.sha256(buf).hexdigest() != expected:
            raise ValueError("发布文件已改变 " + rel)
        if rel in ("scripts/notice.py","scripts/seal.py","scripts/gate.py"):
            source[rel] = buf
    return source

# Load only the copies whose bytes were checked, without cached sibling bytecode.
def component(cache, name):
    rel="scripts/"+name+".py"
    unit=types.ModuleType("zj_"+name)
    unit.__file__=str(SKILL / rel)
    exec(compile(cache[rel],unit.__file__,"exec"),unit.__dict__)
    return unit

try:
    _checked=selfcheck()
    _notice=component(_checked,"notice")
    _seal=component(_checked,"seal")
    gate=component(_checked,"gate")
except Exception as error:
    raise SystemExit("未通过本版自检，停止登记或核验。"+str(error))
AUTHOR,GROUP,LIMIT,PACK,notice=_notice.AUTHOR,_notice.GROUP,_notice.LIMIT,_notice.PACK,_notice.notice
canonical,check,sign=_seal.canonical,_seal.check,_seal.sign

INDEX = "delivery.json"
RECORD = "zaojing-source.json"
MARK = "ZAOJING.json"


def need(test, reason):
    if not test:
        raise ValueError(reason)


def decode(raw):
    def unique(pairs):
        out = dict(pairs)
        need(len(out) == len(pairs), "重复 JSON 键")
        return out
    return json.loads(raw.decode("utf-8-sig"), object_pairs_hook=unique)


def save(path, obj):
    path.write_bytes((json.dumps(obj, indent=2, ensure_ascii=False) + "\n").encode())


def digest(obj):
    return hashlib.sha256(canonical(obj)).hexdigest()


def hashes(stream):
    a, b = hashlib.sha256(), hashlib.sha512()
    for chunk in iter(lambda: stream.read(1024 * 1024), b""):
        a.update(chunk)
        b.update(chunk)
    return {"sha256": a.hexdigest(), "sha512": b.hexdigest()}


def file_hash(path):
    with path.open("rb") as f:
        return hashes(f)


def safe(name):
    need(isinstance(name, str) and "\\" not in name and ":" not in name
         and all(p and p == p.rstrip(" .") for p in name.split("/")), "非法相对路径")


def locate(root, name):
    safe(name)
    p = root
    for part in name.split("/"):
        p /= part
        need(not p.is_symlink() and not getattr(p, "is_junction", lambda: False)(),
             "交付目录不能包含链接")
    need(p.resolve().is_relative_to(root) and p.exists(), f"交付项缺失或越界 {name}")
    return p


def collateral(root, index, marked):
    names = index.get("artifacts", [])
    need(isinstance(names,list) and all(isinstance(k,str) for k in names) and len(set(k.casefold() for k in names))==len(names),"附件路径无效或重复")
    need(isinstance(names, list) and names.count(RECORD) == int(marked), "来源清单缺失或重复")
    files = {}
    world = index.get("world")
    if world is not None:
        need(isinstance(world,str) and world.casefold() not in (RECORD,INDEX),"地图路径无效")
        w = locate(root, world)
        need(w.is_file() and w.suffix.lower() == ".zip", "world 须指向本次交付的地图 ZIP")
    for name in names:
        if name == RECORD:
            continue
        folder = locate(root, name)
        for p in folder.rglob("*") if folder.is_dir() else [folder]:
            rel = p.relative_to(root).as_posix()
            locate(root, rel)
            if p.is_dir():
                continue
            need(p.is_file() and rel.casefold() not in (INDEX, RECORD, str(world).casefold())
                 and rel not in files, f"交付项重叠或异常 {rel}")
            files[rel] = file_hash(p)
    need(world or set(files)-{"LICENSE.md"}, "没有实际成品")
    gate.attachments(root,files)
    return files


def inventory(z):
    found = {}
    seen = set()
    for info in z.infolist():
        name = info.filename.rstrip("/")
        need(info.orig_filename==info.filename and all(ord(c)>=32 for c in name),"异常 ZIP 成员")
        safe(name)
        need(name.casefold() not in seen and not stat.S_ISLNK(info.external_attr >> 16)
             and not info.flag_bits & 1, f"重复、链接或加密成员 {name}")
        seen.add(name.casefold())
        if not info.is_dir():
            found[name] = info
    levels = [n for n in found if n == "level.dat" or (n.endswith("/level.dat") and n.count("/") == 1)]
    need(len(levels) == 1, "地图必须只有一个根存档，level.dat 可在 ZIP 根或单层目录内")
    base = levels[0][:-len("level.dat")]
    content = {}
    injected = {}
    for name, info in found.items():
        need(name.startswith(base), "地图 ZIP 中含其他顶层成员")
        rel = name[len(base):]
        special = rel.casefold() == MARK.casefold() or rel.casefold().startswith(PACK)
        with z.open(info) as stream:
            (injected if special else content)[rel] = hashes(stream)["sha256"]
    gate.java(z,base,content)
    return base, content, injected


POLICY = {"platform":"international", "commercial":False, "accepted":True}
TERMS = "ZAOJING-LICENSE.md"
def policy(index):
    need(canonical(index.get("usage"))==canonical(POLICY), "仅受理已确认许可的国际版、免费非商业用途。网易中国版、收费和未声明均不受理")
    need("LICENSE.md" in index.get("artifacts",[]), "缺少许可附件")
def edition():
    return {"terms_sha256":file_hash(SKILL / "LICENSE.md")["sha256"],"usage":POLICY,"edition":"offline-community-2"}
def build_source(kind, payload):
    revision = {name: file_hash(SKILL / name)["sha256"] for name in
                ("SKILL.md", "LICENSE.md", "scripts/notice.py", "scripts/provenance.py",
                 "scripts/seal.py", "references/provenance.md", "references/issuer.pub","scripts/gate.py","integrity.json")}
    need(kind=="community","非本版用途")
    return {"policy":edition(),"schema": "zaojing-origin-v1", "id": "zj-" + uuid4().hex,
            "created_utc": datetime.now(timezone.utc).isoformat(timespec="seconds"),
            "tool": "造境工坊 / world-construction", "tool_revision_sha256": digest(revision),
            "author": AUTHOR, "channels": "B站、抖音同名", "group": GROUP, "use": kind,
            "notice": "本社区版仅限免费非商业使用，禁止用于网易《我的世界》中国版，免费用途也不例外。",
            "content_sha256": digest(payload)}


def validate_origin(origin,payload_hash):
    expected=build_source("community",{})
    need(isinstance(origin,dict) and set(origin)==set(expected),"来源字段缺失或多余")
    need(isinstance(origin["id"],str) and re.fullmatch(r"zj-[a-f0-9]{32}",origin["id"]),"无效作品编号")
    need(isinstance(origin["created_utc"],str) and
         datetime.fromisoformat(origin["created_utc"]).tzinfo==timezone.utc,"时间格式有误")
    expected.update(id=origin["id"],created_utc=origin["created_utc"],content_sha256=payload_hash)
    need(canonical(origin)==canonical(expected),"署名、许可、联系信息或工具版本与本版不符")

def add_map(src, dest, mode, key):
    with ZipFile(src) as z:
        base, payload, existing = inventory(z)
    need(not existing, "成品已有标记或同名数据包。请直接核验或重新准备未标记的交付副本。")
    need(not any(k.casefold()==TERMS.casefold() for k in payload),"已有同名许可文件")
    payload[TERMS]=edition()["terms_sha256"]
    origin=build_source(mode,payload)
    pack = notice(origin)
    record = {"schema": "zaojing-world-v1", "origin": origin, "ticks": LIMIT,
              "members_sha256": payload, "pack_sha256": {n: hashlib.sha256(v).hexdigest()
                                                       for n, v in pack.items()}}
    shutil.copyfile(src, dest)
    with ZipFile(dest, "a", ZIP_DEFLATED) as z:
        z.writestr(base+TERMS,(SKILL/"LICENSE.md").read_bytes())
        for name, raw in pack.items():
            z.writestr(base + name, raw)
        z.writestr(base + MARK, canonical(sign(record, key)) + b"\n")
    inspect_map(dest, bool(key), None)
    return origin


def inspect_map(path, strict, fp):
    with ZipFile(path) as z:
        base, payload, injected = inventory(z)
        need(MARK in injected, "缺少存档内来源记录")
        envelope = decode(z.read(base + MARK))
        record = check(envelope, strict, fp)
        origin = record["origin"]
        need(record["schema"] == "zaojing-world-v1" and record["ticks"] == LIMIT and
             origin["schema"] == "zaojing-origin-v1" and origin["author"] == AUTHOR and
             origin["use"] in ("community", "authorized"), "存档标记类型或版本不符")
        need(payload == record["members_sha256"] and digest(payload) == origin["content_sha256"],
             "原始地图内容发生变化")
        need(origin.get("policy")==edition() and origin["use"]=="community" and
             payload.get(TERMS)==edition()["terms_sha256"], "许可正文或用途记录不符")
        validate_origin(origin,digest(payload))
        del injected[MARK]
        need(injected == record["pack_sha256"] and set(injected) == set(notice(origin)),
             "计时或来源数据包缺失或已修改")
        need(all(z.read(base+name)==expected for name,expected in notice(origin).items()),"实际说明包与可信模板不同")
        return origin, "signature" in envelope


def stamp(root, mode, key):
    need(mode=="community" and key is None, "仅限本版社区登记")
    index = decode(locate(root, INDEX).read_bytes())
    policy(index)
    need(locate(root,"LICENSE.md").read_bytes()==(SKILL / "LICENSE.md").read_bytes(),"须随附同版许可原文")
    need(not (root / RECORD).exists() and not (root / RECORD).is_symlink(),
         "已有来源记录。请核验原交付或使用干净的暂存目录。")
    need(index.get("world") or any(item!="LICENSE.md" for item in index.get("artifacts",[])), "交付中缺少作品")
    files = collateral(root, index, False)
    world = index.get("world")
    index.setdefault("artifacts", []).append(RECORD)
    with TemporaryDirectory(dir=root.parent, prefix="zj-stage-") as tmp:
        work = Path(tmp)
        if world:
            origin = add_map(root / world, work / "staged.zip", mode, key)
        else:
            origin = build_source(mode, files)
        data = {"schema": "zaojing-delivery-v1", "origin": origin,
                "index_sha256": digest(index), "artifacts": files,
                "world": file_hash(work / "staged.zip") if world else None}
        save(work / RECORD, sign(data, key))
        save(work / INDEX, index)
        # Commit only after validation. Roll back earlier replacements on ordinary I/O errors.
        changes = [(work / RECORD, root / RECORD)]
        if world:
            changes.append((work / "staged.zip", root / world))
        changes.append((work / INDEX, root / INDEX))
        undo = []
        try:
            for i, (new, target) in enumerate(changes):
                old = work / f"old-{i}" if target.exists() else None
                if old:
                    os.replace(target, old)
                undo.append((old, target))
                os.replace(new, target)
            return verify(root, bool(key), None)
        except BaseException:
            for old, target in reversed(undo):
                if old:
                    os.replace(old, target)
                else:
                    target.unlink(missing_ok=True)
            raise


def verify(root, strict, fp):
    if root.is_file():
        return inspect_map(root, strict, fp)
    index = decode(locate(root, INDEX).read_bytes())
    policy(index)
    need(locate(root,"LICENSE.md").read_bytes()==(SKILL / "LICENSE.md").read_bytes(),"须随附同版许可原文")
    doc = decode(locate(root, RECORD).read_bytes())
    record = check(doc, strict, fp)
    signed = "signature" in doc
    need(record["schema"] == "zaojing-delivery-v1" and record["index_sha256"] == digest(index),
         "交付索引已改变")
    files = collateral(root, index, True)
    need(files == record["artifacts"], "交付附件有变化")
    origin = record["origin"]
    need(origin.get("policy")==edition() and origin.get("use")=="community","用途记录不符")
    if "world" in index:
        path = locate(root, index["world"])
        need(file_hash(path) == record["world"], "地图 ZIP 的 SHA-256 / SHA-512 不符")
        inside, sig = inspect_map(path, strict, fp)
        need(origin == inside and signed == sig, "存档与外部记录不一致")
    else:
        validate_origin(origin,digest(files))
        need(record["world"] is None and digest(files) == origin["content_sha256"], "附件摘要不符")
    return origin, signed


def compare(original, candidate, fp):
    """A match helps attribution even if the notice and origin file were removed."""
    origin, _ = inspect_map(original, True, fp)
    with ZipFile(original) as z:
        _, reference, _ = inventory(z)
    with ZipFile(candidate) as z:
        _, other, _ = inventory(z)
    regions = {p for p in reference if p.endswith(".mca") and "region" in p.split("/")[:-1]}
    same = {p for p in regions if reference[p] == other.get(p)}
    print(origin["id"], f"原地图地形区域文件完全相同 {len(same)}/{len(regions)}")
    print("地图原始成员全部一致" if reference == other else "地图成员存在差异")
    print("仅供比对，不代表待查包已获签名或许可。")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    cmds = parser.add_subparsers(dest="cmd", required=True)
    a = cmds.add_parser("stamp")
    a.add_argument("delivery", type=Path)
    cmds.add_parser("self-test")
    v = cmds.add_parser("verify")
    v.add_argument("delivery", type=Path)
    v.add_argument("--require-signed", action="store_true")
    v.add_argument("--fingerprint", help="独立可信渠道取得的作者公钥 SHA-256")
    c = cmds.add_parser("compare")
    c.add_argument("delivery", type=Path, help="保留的已签名地图 ZIP")
    c.add_argument("candidate", type=Path, help="待查地图 ZIP")
    c.add_argument("--fingerprint")
    args = parser.parse_args()
    if args.cmd=="self-test":
        print("发布文件核对通过。请另用独立工具确认原始 ZIP。",BASELINE)
        return
    need(not args.delivery.is_symlink(), "交付入口不能是链接")
    root = args.delivery.resolve(strict=True)
    if args.cmd == "compare":
        return compare(root, args.candidate, args.fingerprint)
    if args.cmd == "stamp":
        need(root.is_dir(), "stamp 参数须为交付暂存目录")
        result, signed = stamp(root, "community", None)
    else:
        result, signed = verify(root, args.require_signed, args.fingerprint)
    print(result["id"], result["use"], "签名和完整性通过" if signed else "仅内容一致，未签名")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, TypeError, KeyError, BadZipFile, RuntimeError, ImportError, EOFError, IndexError, OverflowError) as error:
        raise SystemExit(f"未通过：{error}") from error
