import zipfile, os, struct
for p in [r"D:\鉴迹\权限鉴视\应用\build\outputs\apk\debug\应用-debug.apk", r"D:\鉴迹\权限鉴视\权限鉴视-1.3.1.apk"]:
    f = size = os.path.getsize(p)
    with open(p,'rb') as fh:
        fh.seek(0,2); size=fh.tell()
        fh.seek(-22,2)
        tail=fh.read(22)
        # find EOCD properly
        fh.seek(max(0,size-70000))
        buf=fh.read()
    i=buf.find(b'PK\x05\x06')
    cd_size, cd_off = struct.unpack('<II', buf[i+12:i+20])
    comment_len = struct.unpack('<H', buf[i+20:i+22])[0]
    print(p)
    print("  file size      :", size)
    print("  eocd offset    :", size-70000+i if size>70000 else i)
    print("  cd size/offset :", cd_size, cd_off)
    print("  comment len    :", comment_len)
    z=zipfile.ZipFile(p)
    print("  entries        :", len(z.infolist()))
    print("  sum compressed :", sum(x.compress_size for x in z.infolist()))
    print("  sum local hdr  :", sum(x.header_offset for x in z.infolist()) )
    print("  gap = size - (cd_off+cd_size+22+comment):", size-(cd_off+cd_size+22+comment_len))
    z.close()
