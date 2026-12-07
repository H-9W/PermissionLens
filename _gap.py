import zipfile
for p in [r"D:\鉴迹\权限鉴视\应用\build\outputs\apk\debug\应用-debug.apk", r"D:\鉴迹\权限鉴视\权限鉴视-1.3.1.apk"]:
    z = zipfile.ZipFile(p)
    infos = sorted(z.infolist(), key=lambda x: x.header_offset)
    gaps = []
    prev_end = 0
    for i in infos:
        # local header: 30 + name + extra
        import struct
        with open(p,'rb') as f:
            f.seek(i.header_offset)
            h = f.read(30)
            nlen, elen = struct.unpack('<HH', h[26:30])
        start_data = i.header_offset + 30 + nlen + elen
        end_data = start_data + i.compress_size
        if start_data - prev_end > 8:
            gaps.append((prev_end, start_data - prev_end, i.filename))
        prev_end = max(prev_end, end_data)
    print(p)
    print("  total gap bytes:", sum(g[1] for g in gaps), " count:", len(gaps))
    for g in sorted(gaps, key=lambda x:-x[1])[:6]:
        print("   gap", g[1], "at", g[0], "before", g[2])
    z.close()
