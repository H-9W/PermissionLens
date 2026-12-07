import zipfile, re
for p in [r"D:\鉴迹\权限鉴视\权限鉴视-1.3.1.apk", r"D:\鉴迹\权限鉴视\权限鉴视-1.3.2.apk"]:
    z=zipfile.ZipFile(p)
    d=z.read("classes.dex")
    print(p, "dex bytes", len(d))
    for kw in ["待安装版本", "下载进度文案", "稍后", "跳过这个版本"]:
        b=kw.encode("utf-8")
        print("   ", kw, d.count(b))
    man=z.read("AndroidManifest.xml")
    print("    manifest versionName hits 1.3.1:", man.count(b"1.3.1"), " 1.3.2:", man.count(b"1.3.2"))
    z.close()
