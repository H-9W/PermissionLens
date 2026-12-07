import zipfile
p=r"D:\鉴迹\权限鉴视\权限鉴视-1.3.2.apk"
z=zipfile.ZipFile(p)
h=z.read("assets/about.html").decode("utf-8")
print("about.html 版本1.3.2:", h.count("1.3.2"), " 仍在提1.3.1:", h.count("1.3.1"))
for kw in ["把更新磨顺了","取消就是真的取消","点一下就能装","版本历史"]:
    print("  ", kw, kw in h)
d=z.read("classes4.dex")
for kw in ["待安装版本","下载进度文案","恢复下载界面","收起进度框"]:
    print("  dex4", kw, d.count(kw.encode()))
z.close()
