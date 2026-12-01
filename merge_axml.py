"""Insert an independently aapt-compiled activity while retaining original typed AXML nodes.
Only string-pool indexes are remapped for the inserted subtree. Original resource references,
permissions, providers, aliases and other component attributes remain byte-for-byte intact.
"""
import struct
U32=struct.Struct('<I')
NONE=0xffffffff
def chunks(data):
    if struct.unpack_from('<HH',data)!=(3,8):raise ValueError('Not an Android binary XML document')
    if U32.unpack_from(data,4)[0]!=len(data):raise ValueError('Incorrect document length')
    at=8
    while at<len(data):
        kind,header,size=struct.unpack_from('<HHI',data,at)
        if size<header or size<8 or at+size>len(data):raise ValueError('Invalid chunk')
        yield kind,data[at:at+size]
        at+=size
def length8(data,at):
    n=data[at];at+=1
    if n&128:n=((n&127)<<8)|data[at];at+=1
    return n,at
def length16(data,at):
    n=struct.unpack_from('<H',data,at)[0];at+=2
    if n&0x8000:n=((n&0x7fff)<<16)|struct.unpack_from('<H',data,at)[0];at+=2
    return n,at
def strings(chunk):
    _,header,_,count,styles,flags,start,_=struct.unpack_from('<HHIIIIII',chunk)
    if styles:raise ValueError('Styled manifest strings unsupported')
    out=[]
    for i in range(count):
        pos=start+U32.unpack_from(chunk,header+4*i)[0]
        if flags&0x100:
            _,pos=length8(chunk,pos);length,pos=length8(chunk,pos);out.append(chunk[pos:pos+length].decode('utf-8'))
        else:
            length,pos=length16(chunk,pos);out.append(chunk[pos:pos+length*2].decode('utf-16le'))
    return out
def encode_length(n):
    if n>32767:raise ValueError('Manifest string too long')
    return bytes([n]) if n<128 else bytes([(n>>8)|128,n&255])
def pool(values):
    offsets=[];data=bytearray()
    for value in values:
        offsets.append(len(data));raw=value.encode('utf-8');units=len(value.encode('utf-16le'))//2
        data.extend(encode_length(units)+encode_length(len(raw))+raw+b'\0')
    data.extend(b'\0'*((-len(data))%4));start=28+4*len(values)
    return struct.pack('<HHIIIIII',1,28,start+len(data),len(values),0,0x100,start,0)+b''.join(U32.pack(n) for n in offsets)+data
def resource_map(chunk):return list(struct.unpack('<'+'I'*((len(chunk)-8)//4),chunk[8:]))
def attrs(chunk):
    start,size,count=struct.unpack_from('<HHH',chunk,24)
    if size!=20:raise ValueError('Unknown attribute layout')
    for i in range(count):yield 16+start+size*i
def remap_node(chunk,mapping):
    data=bytearray(chunk);kind=struct.unpack_from('<H',data)[0]
    def fix(offset):
        old=U32.unpack_from(data,offset)[0]
        if old!=NONE:U32.pack_into(data,offset,mapping[old])
    fix(12)
    if kind in (0x102,0x103):
        fix(16);fix(20)
        if kind==0x102:
            for offset in attrs(data):
                fix(offset);fix(offset+4);fix(offset+8)
                if data[offset+15]==3:fix(offset+16)
    else:raise ValueError('Unexpected node in activity subtree')
    return bytes(data)
def merge(original,overlay):
    base=list(chunks(original));extra=list(chunks(overlay))
    base_strings=strings(next(c for k,c in base if k==1));overlay_strings=strings(next(c for k,c in extra if k==1))
    old_map=resource_map(next(c for k,c in base if k==0x180));extra_map=resource_map(next(c for k,c in extra if k==0x180))
    merged_strings=list(base_strings);merged_map=list(old_map);first={}
    for i,text in enumerate(merged_strings):first.setdefault(text,i)
    resource_indexes={rid:i for i,rid in enumerate(old_map) if rid}
    mapping={}
    for i,text in enumerate(overlay_strings):
        rid=extra_map[i] if i<len(extra_map) else 0
        if rid:
            if rid in resource_indexes:index=resource_indexes[rid]
            else:
                index=len(merged_strings);merged_strings.append(text);first.setdefault(text,index)
                merged_map.extend([0]*max(0,index+1-len(merged_map)));merged_map[index]=rid;resource_indexes[rid]=index
        else:
            if text not in first:first[text]=len(merged_strings);merged_strings.append(text)
            index=first[text]
        mapping[i]=index
    version='5.2.2-shiguang.8'
    if version not in first:first[version]=len(merged_strings);merged_strings.append(version)
    activity=[];depth=0
    for kind,node in extra:
        if kind==0x102:
            name=overlay_strings[U32.unpack_from(node,20)[0]]
            if depth or name=='activity':depth+=1;activity.append(remap_node(node,mapping))
        elif kind==0x103 and depth:
            activity.append(remap_node(node,mapping));depth-=1
    if not activity or depth:raise ValueError('No complete compiled activity')
    added=b''.join(activity);result=[];inserted=False
    for kind,node in base:
        if kind==1:node=pool(merged_strings)
        elif kind==0x180:node=struct.pack('<HHI',0x180,8,8+len(merged_map)*4)+b''.join(U32.pack(n) for n in merged_map)
        elif kind==0x102 and base_strings[U32.unpack_from(node,20)[0]]=='manifest':
            data=bytearray(node)
            for offset in attrs(data):
                name=base_strings[U32.unpack_from(data,offset+4)[0]]
                if name=='versionName':
                    U32.pack_into(data,offset+8,first[version]);data[offset+15]=3;U32.pack_into(data,offset+16,first[version])
                elif name=='versionCode':
                    U32.pack_into(data,offset+8,NONE);data[offset+15]=0x10;U32.pack_into(data,offset+16,5220148)
            node=bytes(data)
        elif kind==0x103 and base_strings[U32.unpack_from(node,20)[0]]=='application':
            if inserted:raise ValueError('Multiple application nodes')
            result.append(added);inserted=True
        result.append(node)
    if not inserted:raise ValueError('Application node missing')
    content=b''.join(result)
    return struct.pack('<HHI',3,8,8+len(content))+content
