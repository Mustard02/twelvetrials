"""Inspect the staged delivery locally. Never run a file in the work being checked."""
from zipfile import ZipFile, is_zipfile
import io, json, re, stat, zlib
def need(ok, why):
    if not ok: raise ValueError(why)

def small(z, info, limit=2**20):
    need(info.file_size <= limit,'超出离线检查额度 '+info.filename)
    return z.read(info)

def title(data):
    try:
        import nbtlib
    except ImportError:
        raise ValueError('检查地图需要 Python 包 nbtlib，请在制作环境中安装后再试')
    stream=zlib.decompressobj(31)
    raw=stream.decompress(data,16*1024*1024)
    need(stream.eof and not stream.unused_data,'level.dat 应为单份 Java NBT')
    buf=io.BytesIO(raw)
    doc=nbtlib.File.parse(buf)
    need(buf.tell()==len(raw) and 'Data' in doc,'地图元数据结构异常')
    root=doc['Data']
    need(int(root.get('DataVersion',0))==3955,'此地图登记流程限 Java 1.21.1')
    cfg=root.get('DataPacks',{})
    disabled={str(x).casefold() for x in cfg.get('Disabled',[])}
    need(not disabled.intersection({'file/zaojing_notice','file/zaojing_notice.zip'}),'地图明确禁用了随附说明包')

def parts(path):
    need(isinstance(path,str) and path and ':' not in path and '\\' not in path and
         all(p and p.rstrip(' .')==p for p in path.split('/')) and
         all(ord(c)>=32 for c in path),'附件内部路径不规范')
    return path.casefold().split('/')

def asset(name):
    p=parts(name)
    need(p[-1] not in ('level.dat','level.dat_old') and not p[-1].endswith('.mcworld') and
         not ('db' in p and (p[-1]=='current' or p[-1].endswith('.ldb'))) and
         not (len(p)>1 and p[-2]=='region' and p[-1].endswith('.mca')),
         '附件中含地图存档，地图必须单独登记到 world '+name)

def read_tag(raw):
    d=json.loads(raw.decode('utf-8-sig'))
    need(isinstance(d,dict) and not d.get('replace',False),'另一个数据包会替换加载或计时标签')
    need(not any(str(x.get('id','') if isinstance(x,dict) else x).lstrip('#').casefold()
                 in ('zaojing:load','zaojing:tick','zaojing:read') for x in d.get('values',[])),
         '其他数据包重复引用了造境计时入口')

def datapack(z,info,path):
    p='/'+path.casefold()
    need('/data/zaojing/' not in p,'与造境使用的命名空间重叠 '+path)
    if p.endswith(('/data/minecraft/tags/function/load.json','/data/minecraft/tags/function/tick.json')):
        read_tag(small(z,info))
    if p.endswith('.mcfunction'):
        raw=small(z,info,4*1024*1024)
        for row in raw.decode('utf-8-sig').splitlines():
            if row.lstrip().startswith('#'):continue
            need(not any(k in row.casefold() for k in
                ('zj_read_v1','zaojing.read_v1','zaojing:read','zaojing:load','zaojing:tick','file/zaojing_notice')),
                 '已有命令与登记包的计时或已读记录冲突 '+path)

def subarchive(source,budget,depth=0,pack=False):
    need(depth<=3,'内层压缩包超过可检查深度')
    with ZipFile(source) as z:
        seen=set()
        for info in z.infolist():
            n=info.filename.rstrip('/')
            parts(n)
            budget[0]+=1
            budget[1]+=info.file_size
            need(budget[0]<=60000 and budget[1]<=2**31 and info.file_size<=2**29,'附件检查额度不足')
            need(info.orig_filename==info.filename and n.casefold() not in seen and not info.flag_bits&1
                 and not stat.S_ISLNK(info.external_attr>>16),'内层包含重复、加密或链接项目')
            seen.add(n.casefold())
            if info.is_dir():continue
            asset(n)
            if pack:datapack(z,info,n)
            with z.open(info) as f:magic=f.read(4)
            if magic.startswith((b'PK\x03\x04',b'PK\x05\x06')) or n.casefold().endswith(('.zip','.jar')):
                subarchive(io.BytesIO(small(z,info,128*1024*1024)),budget,depth+1,pack)
def attachments(root,files):
    budget=[0,0]
    for name in files:
        asset(name)
        path=root/name
        if is_zipfile(path) or name.casefold().endswith(('.zip','.jar')):
            subarchive(path,budget)

def java(z,base,content):
    need(sum(i.file_size for i in z.infolist())<=4*2**30 and len(z.infolist())<=65536,'地图超过离线检查额度')
    title(small(z,z.getinfo(base+'level.dat'),4*1024*1024))
    regions=0;budget=[0,0]
    for name in content:
        k=name.casefold()
        f=z.getinfo(base+name)
        if name=='level.dat':continue
        if k=='level.dat_old':continue
        if re.fullmatch(r'region/r\.-?[0-9]+\.-?[0-9]+\.mca',name):
            need(f.file_size>=8192 and f.file_size%4096==0,'地图区域文件长度不符')
            with z.open(f) as src:
                entries=src.read(4096)
            for j in range(0,4096,4):
                n=int.from_bytes(entries[j:j+3],'big')
                count=entries[j+3]
                if n or count:
                    need(n>=2 and count and (n+count)*4096<=f.file_size,'区域索引超出文件')
                    regions+=1
            continue
        need(not k.endswith('/level.dat') and not k.startswith('db/') and not k.endswith('.mcworld'),
             '存档内存在第二套地图或不符合 Java 结构的数据库')
        ispack=k.startswith('datapacks/')
        if ispack:datapack(z,f,name)
        if k.endswith(('.zip','.jar','.mcpack','.mcaddon')):
            subarchive(io.BytesIO(small(z,f,128*1024*1024)),budget,pack=ispack)
    need(regions>0,'地图中未找到主世界区域数据')
