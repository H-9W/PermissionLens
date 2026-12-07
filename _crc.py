import zipfile
for p in [r"D:\鉴迹\权限鉴视\权限鉴视-1.3.1.apk", r"D:\鉴迹\权限鉴视\应用\build\outputs\apk\debug\应用-debug.apk", r"D:\鉴迹\权限鉴视\权限鉴视-1.3.2.apk"]:
    z=zipfile.ZipFile(p)
    m={i.filename:(i.CRC,i.file_size,i.compress_size) for i in z.infolist()}
    print(p)
    for n in ["classes.dex","classes2.dex","assets/about.html","resources.arsc"]:
        print("  ", n, m.get(n))
    z.close()
