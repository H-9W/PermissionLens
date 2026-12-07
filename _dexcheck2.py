import zipfile
p=r"D:\鉴迹\权限鉴视\权限鉴视-1.3.2.apk"
z=zipfile.ZipFile(p)
for n in ["classes.dex","classes2.dex","classes3.dex","classes4.dex","classes5.dex","classes6.dex"]:
    try:
        d=z.read(n)
    except KeyError:
        print(n,"missing"); continue
    print(n, len(d), "检查更新:",d.count("检查更新".encode()), "下载并安装:",d.count("下载并安装".encode()), "稍后:",d.count("稍后".encode()), "重试:",d.count("重试".encode()))
z.close()
