import math, pathlib, sys
S = float(sys.argv[1]); ang = math.radians(-35); piv = (50.0, 51.0); cx, cy = 54.0, 54.0
def T(p):
    x, y = p[0]-piv[0], p[1]-piv[1]
    return (cx + (x*math.cos(ang) - y*math.sin(ang))*S, cy + (x*math.sin(ang) + y*math.cos(ang))*S)
red  = [(18,40),(32,40),(36,62),(50,62),(64,62),(68,40),(82,40)]
blue = [(18,62),(32,62),(36,40),(50,40),(64,40),(68,62),(82,62)]
def cubic_d(pts):
    p=[T(q) for q in pts]
    return "M%.2f,%.2f C%.2f,%.2f %.2f,%.2f %.2f,%.2f C%.2f,%.2f %.2f,%.2f %.2f,%.2f" % tuple(v for q in p for v in q)
W = 14*S
def bez(p0,p1,p2,p3,t):
    u=1-t; return (u*u*u*p0[0]+3*u*u*t*p1[0]+3*u*t*t*p2[0]+t*t*t*p3[0], u*u*u*p0[1]+3*u*u*t*p1[1]+3*u*t*t*p2[1]+t*t*t*p3[1])
def dbez(p0,p1,p2,p3,t):
    u=1-t; return (3*u*u*(p1[0]-p0[0])+6*u*t*(p2[0]-p1[0])+3*t*t*(p3[0]-p2[0]), 3*u*u*(p1[1]-p0[1])+6*u*t*(p2[1]-p1[1])+3*t*t*(p3[1]-p2[1]))
def outline(pts,w):
    p=[T(q) for q in pts]; segs=[(p[0],p[1],p[2],p[3]),(p[3],p[4],p[5],p[6])]; centre=[]; tang=[]
    for s in segs:
        for i in range(0,121):
            t=i/120
            if centre and i==0: continue
            centre.append(bez(*s,t)); d=dbez(*s,t); n=math.hypot(*d); tang.append((d[0]/n,d[1]/n))
    r=w/2
    left=[(c[0]-t[1]*r,c[1]+t[0]*r) for c,t in zip(centre,tang)]; right=[(c[0]+t[1]*r,c[1]-t[0]*r) for c,t in zip(centre,tang)]
    def cap(c,t,sign,steps=16):
        a0=math.atan2(t[0],-t[1]); return [(c[0]+math.cos(a0+sign*math.pi*k/steps)*r, c[1]+math.sin(a0+sign*math.pi*k/steps)*r) for k in range(1,steps)]
    poly=left+cap(centre[-1],tang[-1],-1)+right[::-1]+cap(centre[0],tang[0],+1)
    return "M"+" L".join("%.2f,%.2f"%q for q in poly)+" Z"
red_d, blue_d, clip = cubic_d(red), cubic_d(blue), outline(red,W)
print("reach:", round(max(math.hypot(x-54,y-54) for x,y in [T(q) for q in red+blue])+W/2,1))
R=pathlib.Path("/Users/jess/Documents/Music Theory App/composeApp/src/androidMain/res/drawable")
(R/"ic_launcher_foreground.xml").write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <!-- Note Noodle: the "bold diagonal twist" from the design board. Blue and red noodles cross on sunshine; grape where red passes over blue (the Red + Blue row of the "Every twist color combination" sheet, red matching the Piano card). -->
    <path android:pathData="{red_d}" android:strokeColor="#4D9DF7" android:strokeWidth="{W:.2f}" android:strokeLineCap="round" android:fillColor="#00000000" />
    <path android:pathData="{blue_d}" android:strokeColor="#FF6B5E" android:strokeWidth="{W:.2f}" android:strokeLineCap="round" android:fillColor="#00000000" />
    <group>
        <clip-path android:pathData="{clip}" />
        <path android:pathData="{blue_d}" android:strokeColor="#5B4BDB" android:strokeWidth="{W:.2f}" android:strokeLineCap="round" android:fillColor="#00000000" />
    </group>
</vector>
''')
(R/"ic_launcher_monochrome.xml").write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:pathData="{red_d}" android:strokeColor="#FFFFFFFF" android:strokeWidth="{W:.2f}" android:strokeLineCap="round" android:fillColor="#00000000" />
    <path android:pathData="{blue_d}" android:strokeColor="#FFFFFFFF" android:strokeWidth="{W:.2f}" android:strokeLineCap="round" android:fillColor="#00000000" />
</vector>
''')
