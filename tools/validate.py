#!/usr/bin/env python3
"""Compare the port with the installed Magicard 1.5.0 Mac filter; never prints.
Run: python3 tools/validate.py --library /path/libpronto.dylib --work /path/test-dir
"""
import argparse,ctypes,os,pathlib,re,struct,subprocess,json,hashlib
p=argparse.ArgumentParser();p.add_argument('--library',required=True);p.add_argument('--work',required=True);p.add_argument('--mac-ppd',help='PPD for the installed Mac filter; defaults to the bundled Linux PPD');a=p.parse_args()
root=pathlib.Path(__file__).resolve().parents[1];work=pathlib.Path(a.work).resolve();work.mkdir(parents=True,exist_ok=True)
ppd=root/'app/src/main/assets/pronto100.ppd'
mac_ppd=pathlib.Path(a.mac_ppd).resolve() if a.mac_ppd else ppd
fixture=work/'write-cups'
known_sdk=pathlib.Path('/Library/Developer/CommandLineTools/SDKs/MacOSX26.5.sdk')
sdk_flags=['-isysroot',str(known_sdk)] if known_sdk.exists() else []
subprocess.run(['clang',*sdk_flags,str(root/'tools/write_cups.c'),'-lcups','-o',str(fixture)],check=True)
lib=ctypes.CDLL(str(pathlib.Path(a.library).resolve()));lib.pronto_encode.argtypes=[ctypes.c_char_p]*4;lib.pronto_encode.restype=ctypes.c_int
def normalized(data):
    # Time is the only intentionally nondeterministic field; checksum covers XML.
    return re.sub(rb'<time>\d+</time>',b'<time>TIME</time>',data[:-4])
def checksum(data):
    table=[]
    for n in range(256):
        value=n<<24
        for _ in range(8):value=((value<<1)^ (0x04c11db7 if value&0x80000000 else 0))&0xffffffff
        table.append(value)
    crc=0xffffffff
    for value in data:crc=((crc<<8)&0xffffffff)^table[(crc>>24)^value]
    return crc^0xffffffff
def describe(data):
    end=data.index(b'</prn>\n\x00')+8
    binary_size=int(re.search(rb'<binary-size>(\d+)</binary-size>',data[:end])[1])
    assert len(data)-end-4==binary_size,(len(data),end,binary_size)
    assert data.startswith(b'<?xml version="1.0" encoding="UTF-8"?>\n<prn>\n')
    assert b'<width>1013</width>' in data[:end] and b'<height>642</height>' in data[:end]
    # CRC-32/BZIP2, emitted little endian, covering XML and binary data.
    assert struct.unpack('<I',data[-4:])[0]==checksum(data[:-4])
    return {'bytes':len(data),'binary_bytes':binary_size,'sha256':hashlib.sha256(data).hexdigest(),'crc32_valid':True}
report=[]
for pattern in ['color-bars','black-white','asymmetric-gradient']:
    rgb=work/(pattern+'.rgb')
    with rgb.open('wb') as out:
        out.write(b'P100RGB1'+struct.pack('<II',642,1013))
        for y in range(1013):
            row=bytearray()
            for x in range(642):
                if pattern=='color-bars': c=[(255,0,0),(0,255,0),(0,0,255),(0,255,255),(255,0,255),(255,255,0),(0,0,0),(255,255,255)][min(x*8//642,7)]
                elif pattern=='black-white': c=(0,0,0) if x<117 or y<43 or (x//23+y//31)%2 else (255,255,255)
                else:c=(x*255//641,y*255//1012,(x*3+y*7)%256)
                row.extend(c)
            out.write(row)
    raster=work/(pattern+'.cups');subprocess.run([str(fixture),str(rgb),str(raster)],check=True)
    for mode in ['1ColourYMCK','0ColourYMC','2MonoK']:
        opts='PageSize=1XCR80 CFColourFormat='+mode
        if mode=='2MonoK':opts+=' CFOverCoat=0PrintNoOvercoat CFHoloKote=0PrintNoHoloKote'
        port=work/(pattern+'-'+mode+'-port.prn');mac=work/(pattern+'-'+mode+'-mac.prn')
        rc=lib.pronto_encode(*[str(v).encode() for v in [ppd,rgb,port,opts]]);assert rc==0,rc
        env=os.environ.copy();env['PPD']=str(mac_ppd)
        with mac.open('wb') as out, (work/(pattern+'-'+mode+'-mac.log')).open('wb') as log:subprocess.run(['/usr/libexec/cups/filter/rastertoultra','1','android','Pronto100 card','1',opts,str(raster)],env=env,stdout=out,stderr=log,check=True)
        actual=port.read_bytes();expected=mac.read_bytes()
        info=describe(actual)
        mac_info=describe(expected)
        same=normalized(actual)==normalized(expected)
        if not same:
            n1,n2=normalized(actual),normalized(expected)
            differences=[i for i,(x,y) in enumerate(zip(n1,n2)) if x!=y]
            raise AssertionError((pattern,mode,len(n1),len(n2),differences[:30],n1[:800],n2[:800]))
        report.append({'pattern':pattern,'mode':mode,'matches_installed_mac_driver':True,'mac_reference_ppd':mac_ppd.name,'mac_crc32_valid':mac_info['crc32_valid'],**info});print(pattern,mode,info['bytes'],'MATCH')
(work/'validation.json').write_text(json.dumps(report,indent=2)+'\n');print('PASS:',len(report),'reference comparisons')
