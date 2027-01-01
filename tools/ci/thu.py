from drv import *
import drv; drv.SWIPE=1400
PKG="com.linguaflow.app.thu"; D=f"/data/data/{PKG}"
def prefs(**kv):
    sh(f"am force-stop {PKG}")
    f=sh(f"su 0 ls {D}/shared_prefs").split(); say(f)
    for x in f:
        if not x.endswith(".xml"): continue
        t=adb("shell",f"su 0 cat {D}/shared_prefs/{x}")
        n=t
        for k,v in kv.items(): n=re.sub(rf'(&quot;{k}&quot;:)[a-z0-9]+',rf'\g<1>{v}',n)
        if n!=t:
            open("/tmp/p.xml","w").write(n); adb("push","/tmp/p.xml","/data/local/tmp/p.xml"); sh("chmod 644 /data/local/tmp/p.xml"); sh(f"su 0 sh -c 'cat /data/local/tmp/p.xml > {D}/shared_prefs/{x}'"); say("sửa",x,kv)
def segdrag(n):
    w,h=size(); y=int(h*0.145); sh(f"input tap {w//2} {y}"); time.sleep(1.2); shot(n+"_giua"); sh(f"input swipe {w//2} {y} {w*84//100} {y} 500"); time.sleep(1); shot(n+"_cuoi")
def go(t=8):
    sh(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1"); time.sleep(t); shot(f"0_hoi{int(time.time())%1000}"); tap("Để sau",need=False)
def go_(t=8): sh(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1"); time.sleep(t)
try:
    quiet()
    say(adb("install","-r","-g","/tmp/out/app.apk",timeout=300)); sh("logcat -b crash -c")
    go(14); shot("0_chao"); crash("mở lần đầu")
    w,h=size(); Y=int(h*.926); X=dict(hoc=int(w*.19),choi=int(w*.425),lingua=int(w*.655))
    for mode,tag in ((1,"sang"),(2,"toi")):
        prefs(onboardingDone="true",themeMode=mode,bedtimeLockEnabled="false"); go_(14); sh(f"input tap {int(w*.29)} {int(h*.618)}"); time.sleep(3); shot(f"{tag}_1_hoc"); crash("mở "+tag)
        sh(f"input tap {X['choi']} {Y}"); time.sleep(8); shot(f"{tag}_3_choi"); scroll(1500); shot(f"{tag}_4_choi_cuoi",4); scroll(-1800); time.sleep(3); crash("chơi")
        sh(f"input tap {X['lingua']} {Y}"); time.sleep(8); shot(f"{tag}_5_lingua"); scroll(900); shot(f"{tag}_5b_lingua",4); crash("lingua")
        sh(f"input swipe {X['lingua']} {Y} {X['hoc']} {Y} 1800"); time.sleep(6); shot(f"{tag}_6_keo")
        sh(f"input tap {int(w*.9)} {Y}"); time.sleep(5); shot(f"{tag}_7_khoa"); sh("input keyevent 4"); time.sleep(2); crash("khoá")
except Exception: bad(traceback.format_exc())
finish()
