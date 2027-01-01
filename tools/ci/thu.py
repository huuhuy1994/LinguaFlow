from drv import *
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
    L=["Học","Chơi","Lingua"]
    for mode,tag in ((1,"sang"),(2,"toi")):
        prefs(onboardingDone="true",themeMode=mode,bedtimeLockEnabled="false"); go(12); say("tiền cảnh", sh("dumpsys activity activities | grep -m1 topResumedActivity"))
        crash("mở "+tag); shot(f"{tag}_1_hoc"); scroll(900); shot(f"{tag}_2_cuon",.4)
        tap("Chơi",True,wait=2); shot(f"{tag}_3_choi"); scroll(1500); shot(f"{tag}_4_choi_cuoi"); scroll(-1800); segdrag(f"{tag}_6_seg"); crash("chơi")
        tap("Lingua",True,wait=2); shot(f"{tag}_5_lingua"); crash("lingua")
        tap("Học",True,wait=2); dock_demo(L,f"{tag}_dock",(0.84,1.0)); tap("Học",True,wait=1)
    sh("input keyevent 3")
    for a,n in (("com.linguaflow.app.ui.parent.ParentHubActivity","phuhuynh"),("com.linguaflow.app.ui.settings.SettingsActivity","caidat"),("com.linguaflow.app.ui.exercise.ExerciseActivity","baitap"),("com.linguaflow.app.ui.kids.PictureDictionaryActivity","tudien"),("com.linguaflow.app.ui.kids.MemoryFlipActivity","lat")):
        sh("su 0 am start -n "+PKG+"/"+a); time.sleep(5); shot("z_"+n); crash(n)
        if n=="caidat":
            for k,t in enumerate(("Hồ sơ của bé","Giao diện","Tự cập nhật")): tap(t,wait=1.4); shot(f"z_cd{k}"); tap(t,wait=1.2)
            scroll(1200); shot("z_caidat2")
except Exception: bad(traceback.format_exc())
finish()
