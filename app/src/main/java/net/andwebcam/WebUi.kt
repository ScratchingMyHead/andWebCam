package net.andwebcam

/** The single-page control UI served at "/". */
object WebUi {
    val PAGE: String = """
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>andWebCam</title>
<style>
 :root { color-scheme: dark }
 * { box-sizing: border-box }
 body { margin:0; font-family:system-ui,-apple-system,sans-serif; background:#111; color:#eee }
 header { padding:10px 14px; background:#1b1b1b; display:flex; gap:12px; align-items:center; flex-wrap:wrap }
 header h1 { font-size:16px; margin:0 }
 .grow { flex:1 }
 main { padding:14px }
 .banner { display:grid; grid-template-columns:1fr 1fr; gap:0 26px; background:#1b1b1b; border-radius:8px; padding:6px 14px; margin-bottom:12px }
 .bitem { display:flex; justify-content:space-between; gap:10px; font-size:12.5px; padding:3px 0; border-bottom:1px solid #242424 }
 .bk { color:#888 }
 .bv { color:#eee; font-weight:600 }
 .content { display:flex; gap:14px; align-items:flex-start; flex-wrap:wrap }
 .vleft { flex:1 1 560px; min-width:280px; display:flex; flex-direction:column; gap:10px }
 .vleft .video { flex:0 0 auto; width:100% }
 .video { flex:1 1 560px; min-width:280px; min-height:220px; position:relative; display:flex; align-items:center; justify-content:center; max-height:78vh; overflow:hidden; background:#000; border-radius:8px }
 .video img { display:block; flex:0 0 auto; width:100%; height:auto; max-height:78vh; object-fit:contain; user-select:none; -webkit-user-drag:none }
 .video.fitw img { max-height:none }
 .video.fith img { width:auto; height:78vh; max-width:none }
 .video.oneone img { width:auto; height:auto; max-width:none; max-height:none }
 .video.pannable { cursor:grab }
 .video.grabbing { cursor:grabbing }
 .vload { position:absolute; inset:0; z-index:2; display:none; align-items:center; justify-content:center; color:#777; font-size:13px }
 .video.loading .vload { display:flex }
 .video.loading img { display:none }
 .overlay { position:absolute; inset:0; z-index:4; display:flex; flex-direction:column; gap:6px; align-items:center; justify-content:center; background:#000c; border-radius:8px; color:#bbb; font-size:15px }
 .busy { position:absolute; top:10px; left:10px; z-index:5; display:flex; align-items:center; gap:8px; padding:5px 12px 5px 9px; border:1px solid #33506b; border-radius:20px; background:#000a; color:#cde; font-size:12px }
 .busy .spin { width:11px; height:11px; border-radius:50%; border:2px solid #33506b; border-top-color:#7cc4ff; animation:spin .7s linear infinite }
 .busy.err { border-color:#7a2f2f; color:#f99 }
 .busy.err .spin, .busy.note .spin { display:none }
 .video.applying img { filter:brightness(.7) }
 @keyframes spin { to { transform:rotate(360deg) } }
 .panel { flex:0 1 320px; background:#1b1b1b; border-radius:8px; padding:14px }
 .panel h2 { font-size:12px; text-transform:uppercase; letter-spacing:.06em; color:#8ab; margin:15px 0 6px }
 .panel h2:first-child { margin-top:0 }
 .row { margin:9px 0; display:flex; flex-direction:column; gap:4px }
 label { font-size:13px; color:#bbb }
 select,input[type=text],input[type=password],input[type=number],textarea { background:#0d0d0d; color:#eee; border:1px solid #333; border-radius:6px; padding:7px }
 textarea { font-family:monospace; font-size:12px; min-height:90px; resize:vertical }
 input[type=range] { width:100% }
 button { background:#2b6cb0; color:#fff; border:0; border-radius:6px; padding:9px 12px; cursor:pointer; font-size:13px }
 button.secondary { background:#333 }
 button.danger { background:#8a3030 }
 button:disabled { opacity:.45; cursor:default }
 .actions { display:flex; gap:8px; flex-wrap:wrap }
 .restartActions { margin-top:10px }
 .filebtn { display:inline-flex; align-items:center; justify-content:center; background:#333; color:#fff; border-radius:6px; padding:9px 12px; cursor:pointer; font-size:13px }
 .filebtn:hover { background:#3d3d3d; color:#fff }
 .dbgact { margin-top:14px }
 .paneClose { margin-left:auto; padding:5px 10px; font-size:15px; line-height:1.1; background:#2b2b2b; color:#9ab }
 .paneClose:hover { background:#3a3a3a; color:#fff }
 .iconbtn { display:inline-flex; align-items:center; justify-content:center; padding:8px 10px; background:#333; color:#b9c6d4 }
 .iconbtn:hover:not(:disabled) { background:#3d3d3d; color:#fff }
 .iconbtn.on { background:#2b6cb0; color:#fff }
 .iconbtn.on:hover:not(:disabled) { background:#2b6cb0 }
 .iconbtn:disabled { opacity:.5; cursor:default }
 .iconbtn svg { width:19px; height:19px; display:block; fill:none; stroke:currentColor; stroke-width:1.8; stroke-linecap:round; stroke-linejoin:round }
 .snapTop { margin-right:6px }
 .seg { display:flex }
 .seg button { background:#262626; color:#bbb; padding:7px 10px; font-size:12px; border-radius:0; border-left:1px solid #111 }
 .seg button:hover { background:#333; color:#eee }
 .seg button:first-child { border-radius:6px 0 0 6px; border-left:0 }
 .seg button:last-child { border-radius:0 6px 6px 0 }
 .seg button.on { background:#2b6cb0; color:#fff }
 .hidden { display:none !important }
 .badge { font-size:11px; padding:3px 8px; border-radius:10px; background:#2b6cb0 }
 .badge.anon { background:#555 }
 .badge.locked { background:#7a2f2f }
 .err { color:#f66; font-size:12px; min-height:1.2em; margin:6px 0 0 }
 .rec { color:#ff1744; font-weight:700 }
 .hint { color:#888; font-size:12px; margin:6px 0 0 }
 .vrow { display:flex; align-items:center; gap:8px; margin:7px 0 }
 .vname { flex:1; font-family:monospace; font-size:12px; color:#dde; overflow:hidden; text-overflow:ellipsis; white-space:nowrap }
 .vmeta { font-size:11px; color:#889; white-space:nowrap }
 .vmeta .vsize { color:inherit }
 .vmeta .vsize.wait { color:#c08080 }
 .vmeta .vsize.done { color:#85ad85 }
 .vrel { font-size:11px; color:#667; white-space:nowrap }
 .vrow button { padding:5px 9px; font-size:12px }
 .vrow button svg, .vrow a svg { width:13px; height:13px; display:block; margin:0 auto; fill:currentColor }
 #zones { position:absolute; z-index:3; pointer-events:none }
 #zones polygon, #zones polyline, #zones circle, #zones rect, #zones text { vector-effect:non-scaling-stroke }
 .zid { display:inline-flex; align-items:center; justify-content:center; width:24px; height:24px; border-radius:50%; border:2px solid #ff8a80; color:#fff; font-size:12px; font-weight:700; flex:0 0 auto }
 .zrow, .zhdr { display:grid; grid-template-columns:24px 1fr 31px; gap:8px; align-items:center }
 .zrange { position:relative; height:22px; width:100%; touch-action:none }
 .zrange .ztrack, .zrange .zfill { position:absolute; left:0; top:8px; height:6px; border-radius:3px }
 .zrange .ztrack { right:0; background:#243038 }
 .zrange .zfill { background:#2b6cb0 }
 .zrange .zlevel { position:absolute; top:3px; width:2px; height:16px; margin-left:-1px; background:#fff; opacity:.75 }
 .zrange .zthumb { position:absolute; top:1px; width:16px; height:20px; margin-left:-8px; border-radius:8px; background:#cfd8dc; cursor:ew-resize; box-shadow:0 0 0 1px #111; display:flex; align-items:center; justify-content:center; font-size:10px; font-weight:600; letter-spacing:-.5px; color:#111; user-select:none; -webkit-user-select:none }
 .zrange .zthumb::after { content: attr(data-val) }
 .zrange .zhi { background:#9aa9b3 }
 .zrange .zhi.hidden { display:none }
 .zrange .zhi.unlimited::after { font-size:12px }
 .zrange .zlo { z-index:2 }
 .zrow { margin:7px 0 }
 .zhdr { margin:6px 0 2px; font-size:11px; color:#889 }
 .zhdr span:nth-child(2) { text-align:left }
 .dbg { font-family:monospace; font-size:11px; color:#9aa; background:#0d0d0d; border:1px solid #222; border-radius:6px; padding:6px 8px; max-height:190px; overflow:auto; line-height:1.5 }
 .dbgwrap { width:100% }
 .dbghead { font-size:11px; text-transform:uppercase; letter-spacing:.06em; color:#8ab; margin:0 0 4px }
 .dbghint { text-transform:none; letter-spacing:0; color:#667; margin-left:6px }
 .dbg .dbgline { white-space:pre-wrap }
 .dbg .hi { color:#e8b; }
 .dbg table { border-collapse:collapse; font:inherit; width:100% }
 .dbg th { text-align:left; font-weight:600; color:#8ab; padding:0 8px 3px 0; white-space:nowrap; border-bottom:1px solid #333 }
 .dbg td { padding:1px 8px 0 0; white-space:nowrap }
 .dbg tr:nth-child(even) td { background:#131313 }
 .zrow button { padding:5px 9px; font-size:12px }
 .zrow button svg { width:13px; height:13px; display:block; margin:0 auto; fill:currentColor }
 .vrow input[type=range] { padding:0 }
 .vrow a { display:inline-flex; align-items:center; justify-content:center; background:#333; color:#fff; border-radius:6px; padding:5px 9px; font-size:12px; text-decoration:none }
 .vrow a:hover { background:#3d3d3d }
 .modal { position:fixed; inset:0; z-index:60; background:#000c; display:flex; align-items:center; justify-content:center; padding:16px }
 .mbox { background:#1b1b1b; border-radius:8px; padding:14px 16px; max-width:520px; max-height:82vh; overflow:auto }
 .mbox h2 { font-size:12px; text-transform:uppercase; letter-spacing:.06em; color:#8ab; margin:0 }
 .mbox p { margin:9px 0 0; color:#bbb; font-size:12.5px }
 .mbox p:first-of-type { margin-top:12px }
 .mbox code { background:#0d0d0d; padding:2px 4px; border-radius:4px; font-size:11px; word-break:break-all }
 .mbox a { color:#7cc4ff }
 .recplayer { position:absolute; inset:0; z-index:10; background:#000d; display:flex; flex-direction:column; box-sizing:border-box }
 .recplayer .rpbar { position:absolute; top:0; left:0; right:0; z-index:2; display:flex; align-items:center; gap:8px; padding:8px; color:#eee; background:linear-gradient(rgba(0,0,0,.75), rgba(0,0,0,0)) }
 .recplayer .rpbar span { flex:1; min-width:0; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; font-size:12px }
 .recplayer .rpbar .vrel, .recplayer .rpbar #recPlayerRel { flex:0 0 auto; overflow:visible }
 .recplayer button:not(.paneClose) { display:inline-flex; align-items:center; justify-content:center; background:#333; color:#fff; border:0; border-radius:6px; padding:6px 9px; font-size:12px; flex:0 0 auto }
 .recplayer button:not(.paneClose):hover { background:#3d3d3d }
 .recplayer button:not(.paneClose):disabled { opacity:.4; background:#333 }
 .recplayer button:not(.paneClose) svg { width:13px; height:13px; display:block; fill:currentColor }
 .recplayer a { display:inline-flex; align-items:center; background:#333; color:#fff; border-radius:6px; padding:6px 9px; font-size:12px; text-decoration:none; flex:0 0 auto }
 .recplayer a:hover { background:#3d3d3d }
 .recplayer a svg { width:13px; height:13px; display:block; fill:currentColor }
 .rpfit { position:absolute; inset:0; display:flex; align-items:center; justify-content:center }
 .rpvidwrap { position:relative; flex:0 0 auto; background:#000; overflow:hidden }
 .recplayer video { display:block; width:100%; height:100%; background:#000; object-fit:contain; transition:transform .16s ease-out }
 .recplayer.zoomed #recVidWrap { cursor:grab; touch-action:none }
 .recplayer.zoomed.panning #recVidWrap { cursor:grabbing }
 .recplayer.panning video, .recplayer.zooming video { transition:none }
 .recplayer.cropping #recVidWrap { cursor:crosshair; touch-action:none }
 .cropbox { position:absolute; border:1.5px dashed #7cc4ff; background:rgba(124,196,255,.12); box-sizing:border-box; pointer-events:none }
 .rpnote { position:absolute; left:50%; bottom:64px; transform:translateX(-50%); z-index:3; max-width:80%; padding:6px 11px; border-radius:6px; background:#20262c; color:#eee; font-size:12px; text-align:center; pointer-events:none }
 .recplayer button.on { background:#2c6ea8 }
 .recplayer button.on:hover { background:#357cb9 }
 .rptransport { position:absolute; bottom:0; left:0; right:0; z-index:2; display:flex; align-items:center; gap:9px; padding:10px 8px 8px; background:linear-gradient(rgba(0,0,0,0), rgba(0,0,0,.75)) }
 .rpinfo { position:absolute; bottom:54px; left:0; right:0; z-index:2; text-align:center; font-size:12px; color:rgba(255,255,255,.78); text-shadow:0 1px 2px rgba(0,0,0,.9); pointer-events:none }
 .recplayer .rpbar, .recplayer .rptransport, .recplayer .rpinfo { transition:opacity .25s }
 .recplayer.rpidle .rpbar, .recplayer.rpidle .rptransport, .recplayer.rpidle .rpinfo { opacity:0; pointer-events:none }
 .recplayer.rpidle { cursor:none }
 .rptrack { position:relative; flex:1; height:15px; cursor:pointer; touch-action:none }
 .rptrack::before { content:''; position:absolute; left:0; right:0; top:6px; height:3px; border-radius:2px; background:#3a3a3a }
 .rpfill { position:absolute; left:0; top:6px; height:3px; border-radius:2px; background:#7cc4ff; width:0 }
 .rpmark { position:absolute; top:0; width:2px; height:15px; margin-left:-1px; background:#ffd54f; border-radius:1px; pointer-events:none }
 .rptime { font-size:11px; color:#9ab; white-space:nowrap; font-variant-numeric:tabular-nums }
 #recList { max-height:320px; overflow-y:auto; border:1px solid #222; border-radius:6px; padding-right:2px }
 .vrow.playing { background:#2b2b2b; border-radius:6px }
 #recPlay { width:100%; height:100%; margin:0; background:#000 }
 .panel a { color:#7cc4ff }
 .foot { color:#556; font-size:11px; text-align:right; padding:6px 4px 0; font-family:monospace }
 .check { display:flex; align-items:center; gap:8px; font-size:13px; color:#bbb }
 .inlinechecks { display:flex; gap:16px; flex-wrap:wrap }
 .masked { -webkit-text-security: disc }
 .certbox { margin:10px 0; border:1px solid #222; border-radius:6px; padding:7px 9px }
 .certbox summary { cursor:pointer; font-size:11px; text-transform:uppercase; letter-spacing:.06em; color:#8ab }
 .certbox[open] summary { margin-bottom:6px }
 .certbox .row { margin:6px 0 }
</style>
</head>
<body>
<header>
  <h1>andWebCam</h1>
  <span id="who" class="badge locked">...</span>
  <span class="grow"></span>
  <button id="snap" class="iconbtn snapTop hidden" title="Save a snapshot" aria-label="Save a snapshot"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/><circle cx="12" cy="13" r="4"/></svg></button>
  <button id="sound" class="iconbtn hidden" title="Listen to the camera" aria-label="Listen"><svg viewBox="0 0 24 24" aria-hidden="true"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" fill="currentColor" stroke="none"/><path d="M15.5 8.5a5 5 0 0 1 0 7"/><path d="M18.5 5.5a9 9 0 0 1 0 13"/></svg></button>
  <span class="seg" id="scales">
    <button data-scale="fit" title="Fit the whole frame">Fit</button>
    <button data-scale="w" title="Fit width (drag to pan)">W</button>
    <button data-scale="h" title="Fit height (drag to pan)">H</button>
    <button data-scale="1" title="Actual size, 1:1 (drag to pan)">1:1</button>
  </span>
  <button id="paneToggle" class="iconbtn hidden" title="Hide the settings pane" aria-label="Settings"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.9l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.9.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.9V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></svg></button>
  <button id="recPaneToggle" class="iconbtn hidden" title="Show the recording pane" aria-label="Recording"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="6" fill="#f44336" stroke="none"/></svg></button>
<button id="motionPaneToggle" class="iconbtn hidden" title="Show the motion pane" aria-label="Motion activation"><svg viewBox="0 0 24 24" aria-hidden="true"><polygon points="8 5 16 5 20 19 4 19"/></svg></button>
<button id="logoutBtn" class="iconbtn hidden" title="Log out" aria-label="Log out"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/></svg></button>
  <button id="loginBtn" class="iconbtn" title="Log in" aria-label="Log in"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/><polyline points="10 17 15 12 10 7"/><line x1="15" y1="12" x2="3" y2="12"/></svg></button>
</header>
<main>
  <div class="banner">
    <div class="bitem"><span class="bk">Status</span><span class="bv" id="i_state">-</span></div>
    <div class="bitem"><span class="bk">Video</span><span class="bv" id="i_video">-</span></div>
    <div class="bitem"><span class="bk">Battery</span><span class="bv" id="i_batt">-</span></div>
    <div class="bitem"><span class="bk">Viewers</span><span class="bv" id="i_view">-</span></div>
  </div>
  <div class="content">
    <div class="vleft">
    <div class="video loading" id="video">
      <img id="vid" alt="">
      <svg id="zones" class="hidden" preserveAspectRatio="none" viewBox="0 0 1000 1000"></svg>
      <div class="vload">Loading video...</div>
      <div id="busy" class="busy hidden"><span class="spin"></span><span id="busyText">Applying...</span></div>
      <div id="stopped" class="overlay hidden"><div>Streaming is stopped</div><div id="stoppedHint" style="font-size:12px"></div></div>
      <div id="recPlayerOverlay" class="recplayer hidden">
        <div class="rpbar">
          <button id="recPrev" class="secondary" title="Previous" aria-label="Previous video"></button>
          <button id="recNext" class="secondary" title="Next" aria-label="Next video"></button>
          <button id="recMotion" class="hidden" title="Jump to where the motion started" aria-label="Jump to the motion"></button>
          <span id="recPlayerName">Video</span>
          <span id="recPlayerRel" class="vrel hidden"></span>
          <button id="rpSnap" title="Save this frame as a picture" aria-label="Save this frame"></button>
          <button id="rpCrop" title="Draw a box to zoom into" aria-label="Zoom into a box"></button>
          <button id="rpZoomReset" class="hidden" title="Show the whole frame" aria-label="Show the whole frame"></button>
          <a id="recPlayerDl" href="#" download title="Download" aria-label="Download"></a>
          <button id="recPlayerClose" class="paneClose" title="Close" aria-label="Close">&times;</button>
        </div>
        <div id="recFit" class="rpfit">
          <div id="recVidWrap" class="rpvidwrap">
            <video id="recPlay" playsinline></video>
            <div id="recCropBox" class="cropbox hidden"></div>
          </div>
        </div>
        <div id="rpNote" class="rpnote hidden"></div>
        <div id="rpInfo" class="rpinfo hidden"></div>
        <div class="rptransport">
          <button id="rpPlay" title="Play or pause" aria-label="Play or pause"></button>
          <div id="rpTrack" class="rptrack" title="Seek">
            <div id="rpFill" class="rpfill"></div>
            <div id="rpMark" class="rpmark hidden"></div>
          </div>
          <span id="rpTime" class="rptime">0:00 / 0:00</span>
          <button id="rpMute" title="Mute" aria-label="Mute"></button>
          <button id="rpFull" title="Full screen" aria-label="Full screen"></button>
        </div>
      </div>
    </div>
    <div id="motionDebugWrap" class="dbgwrap hidden">
      <div class="dbghead">Motion debug <span class="dbghint">rises over 2 points, newest first</span></div>
      <div id="motionDebug" class="dbg"><p class="hint">No activations yet.</p></div>
    </div>
    </div>
    <div class="panel hidden" id="admin">
      <div class="actions">
        <button id="toggle">Stop streaming</button>
        <button id="paneClose" class="paneClose" title="Hide the settings pane" aria-label="Hide the settings pane">&raquo;</button>
      </div>
      <p class="err" id="actionMsg"></p>

      <div class="row">
        <label>Camera</label>
        <select id="s_facing"><option value="back">Back</option><option value="front">Front</option></select>
      </div>
      <div class="row">
        <label>Resolution</label>
        <select id="s_res"></select>
      </div>
      <div class="row">
        <label>Frame rate, fps</label>
        <select id="s_fps"></select>
      </div>
      <div class="row">
        <label>JPEG quality: <span id="v_q"></span></label>
        <input id="s_q" type="range" min="10" max="100" step="5">
      </div>
      <div class="row">
        <label>Camera zoom: <span id="v_zoom"></span>x</label>
        <input id="s_zoom" type="range" min="1" max="4" step="0.1">
      </div>
      <div class="row">
        <label>Streaming scale</label>
        <select id="s_scale">
          <option value="25">25%</option>
          <option value="50">50%</option>
          <option value="75">75%</option>
          <option value="100">100%</option>
        </select>
      </div>
      <div class="row">
        <label>Orientation</label>
        <select id="s_orient">
          <option value="0">Landscape</option>
          <option value="90">Portrait</option>
          <option value="180">Landscape (180)</option>
          <option value="270">Portrait (270)</option>
        </select>
      </div>
      <div class="row">
        <label class="check"><input id="s_torch" type="checkbox"> Torch / LED</label>
      </div>
      <div class="row">
        <label class="check"><input id="s_audio" type="checkbox"> Enable audio</label>
      </div>

      <h2>Access</h2>
      <div class="row">
        <label class="check"><input id="s_anon" type="checkbox"> Allow anonymous view-only access</label>
      </div>
      <div class="row">
        <label>Admin page path (blank puts admin at /)</label>
        <input id="s_adminpath" type="text" spellcheck="false" placeholder="e.g. admin for cam2.local/admin">
      </div>

      <details class="certbox">
        <summary>Public proxy</summary>
        <div class="row">
          <label>Public URL (blank disables)</label>
          <input id="s_puburl" type="text" spellcheck="false" placeholder="https://cam2.example.com/">
        </div>
        <div class="row">
          <label>Proxy token</label>
          <input id="s_pubtoken" type="text" class="masked" autocomplete="off" spellcheck="false">
        </div>
        <div class="row">
          <label>Viewing password (blank = none)</label>
          <input id="s_pubpass" type="text" class="masked" autocomplete="off" spellcheck="false">
        </div>
        <p class="hint" id="v_pubstatus"></p>
      </details>

      <details class="certbox">
        <summary>Public certificate</summary>
        <div class="row"><label class="check"><input id="s_cenable" type="checkbox"> Let's Encrypt certificate</label></div>
        <div class="row"><label class="check"><input id="s_ddnsenable" type="checkbox"> DuckDNS address updates</label></div>
        <div class="row">
          <label>Domain</label>
          <input id="s_cdom" type="text" placeholder="cam.duckdns.org" spellcheck="false">
        </div>
        <div class="row">
          <label>DuckDNS token</label>
          <input id="s_ctok" type="text" class="masked" autocomplete="off" spellcheck="false">
        </div>
        <div class="row">
          <label>Validation</label>
          <select id="s_cmethod">
            <option value="dns-01">DNS (DuckDNS TXT)</option>
            <option value="http-01">HTTP (forward port 80)</option>
          </select>
        </div>
        <div class="row">
          <label>Publish address</label>
          <select id="s_cip">
            <option value="lan">Phone's LAN address</option>
            <option value="wan">WAN address</option>
            <option value="none">Do not update</option>
          </select>
        </div>
        <div class="row"><label class="check"><input id="s_cstage" type="checkbox"> Use staging (test certificates)</label></div>
        <div class="row">
          <label>HTTP challenge port</label>
          <input id="s_cport" type="number" min="1" max="65535" value="8080">
        </div>
        <div class="row">
          <label>Public HTTPS port</label>
          <input id="s_pport" type="number" min="1" max="65535" value="8444">
        </div>
        <div class="actions">
          <button id="certSave">Save certificate settings</button>
          <button id="certIssue">Renew certificate</button>
        </div>
        <p class="hint" id="certMsg"></p>
      </details>

      <details class="certbox">
        <summary>Upload recordings</summary>
        <div class="row"><label class="check"><input id="s_upenable" type="checkbox"> Upload finished recordings to an SSH server</label></div>
        <div class="row">
          <label>Server</label>
          <input id="s_uphost" type="text" spellcheck="false" placeholder="server.example.com">
        </div>
        <div class="row">
          <label>Port</label>
          <input id="s_upport" type="number" min="1" max="65535">
        </div>
        <div class="row">
          <label>User</label>
          <input id="s_upuser" type="text" spellcheck="false" autocomplete="off">
        </div>
        <div class="row">
          <label>Sign in with</label>
          <select id="s_upauth">
            <option value="key">Private key</option>
            <option value="password">Password</option>
          </select>
        </div>
        <div class="row up-pass">
          <label>Password</label>
          <input id="s_uppass" type="password" autocomplete="new-password">
        </div>
        <div class="row up-key">
          <label>Private key (paste the whole file)</label>
          <textarea id="s_upkey" spellcheck="false" autocomplete="off" placeholder="-----BEGIN OPENSSH PRIVATE KEY-----"></textarea>
        </div>
        <div class="row up-key">
          <label>Key passphrase (blank if none)</label>
          <input id="s_upphrase" type="password" autocomplete="new-password">
        </div>
        <div class="row">
          <label>This camera's own folder on the server</label>
          <input id="s_updir" type="text" spellcheck="false" placeholder="/var/local/andWebCam/cam2">
        </div>
        <div class="row">
          <label class="check"><input id="s_upvideo" type="checkbox"> Upload videos</label>
          <label class="check"><input id="s_upstill" type="checkbox"> Upload the still that started each motion recording</label>
        </div>
        <div class="row">
          <label>Upload speed limit, KB/s (0 = unlimited)</label>
          <input id="s_uprate" type="number" min="0" max="100000">
        </div>
        <div class="row">
          <label>Date folders</label>
          <div class="inlinechecks">
            <label class="check"><input id="s_upyear" type="checkbox"> Year</label>
            <label class="check"><input id="s_upmonth" type="checkbox"> Month</label>
            <label class="check"><input id="s_upday" type="checkbox"> Day</label>
          </div>
        </div>
        <div class="row"><label class="check"><input id="s_upretain" type="checkbox"> Delete old files on the server after uploading</label></div>
        <div class="row up-retain">
          <label>Keep files for at most (days, 0 = no limit)</label>
          <input id="s_updays" type="number" min="0">
        </div>
        <div class="row up-retain">
          <label>Keep this folder under (GB, 0 = no limit)</label>
          <input id="s_upgb" type="number" min="0">
        </div>
        <div class="actions">
          <button id="upSave">Save upload settings</button>
          <button id="upTest" class="secondary">Test connection</button>
          <button id="upTrust" class="secondary hidden">Trust host key</button>
          <button id="upNow" class="secondary">Upload now</button>
        </div>
        <p class="hint" id="v_upstatus"></p>
        <p class="hint hidden" id="v_uphostkey"></p>
      </details>

      <details class="certbox">
        <summary>Service</summary>
        <div class="row">
          <label>Name (hostname: <span id="v_host">NAME</span>.local)</label>
          <input id="s_name" type="text">
        </div>
        <div class="row">
          <label>HTTPS port</label>
          <input id="s_port" type="number" min="1" max="65535">
        </div>
        <div class="row">
          <label class="check"><input id="auto" type="checkbox"> Start streaming when the service starts</label>
        </div>
        <div class="row"><label class="check"><input id="s_mdns" type="checkbox"> Advertise on the LAN (mDNS)</label></div>
        <button id="apply">Apply service settings</button>
      </details>

      <h2>Admin password</h2>
      <div class="row">
        <label>New password</label>
        <input id="p_new" type="password" autocomplete="new-password">
      </div>
      <button id="pwset">Change password</button>
      <p class="hint" id="pwmsg"></p>

      <h2>Software Update</h2>
      <div class="actions">
        <label class="filebtn" for="apk">Choose APK file</label>
        <input id="apk" type="file" accept=".apk,application/vnd.android.package-archive" style="display:none">
      </div>
      <button id="doUpdate">Update software</button>
      <p class="hint" id="updmsg"></p>
      <p class="hint"><a href="/api/log?lines=2000" target="_blank" rel="noopener">Download log</a></p>
      <div class="actions restartActions">
        <button id="reboot" class="danger">Restart phone</button>
        <button id="doRestart" class="secondary">Restart service</button>
      </div>
    </div>
    <div class="panel hidden" id="recPane">
      <h2>Record</h2>
      <div class="actions">
        <button id="recBtn">Record</button>
        <button id="recPaneClose" class="paneClose" title="Hide the recording pane" aria-label="Hide the recording pane">&raquo;</button>
      </div>
      <p class="err hidden" id="recMsg"></p>
      <p class="hint hidden" id="recNote"></p>
      <p class="hint" id="recBufferHint">Recording includes 10 second pre-roll buffer</p>

      <h2>Storage</h2>
      <div class="row">
        <label>Cap, percent of free space</label>
        <input id="s_cap" type="number" min="1" max="100" step="1" value="10">
      </div>
      <p class="hint" id="recSpace">Free - · cap - · used -</p>
      <div class="row">
        <label>Recording bitrate, Mbit/s (0 = auto)</label>
        <input id="s_bit" type="number" min="0" max="100" step="0.1" value="0">
      </div>

      <h2>Videos</h2>
      <div id="recList">
        <p class="hint">Nothing recorded yet.</p>
      </div>
      <p class="hint"><a href="#" id="dlHelp">Problems downloading?</a></p>
      <p class="hint"><button id="deleteAllVids" class="secondary">Delete all videos</button></p>
    </div>
    <div class="panel hidden" id="motionPane">
      <h2>Motion activation</h2>
      <div class="actions">
        <button id="motionBtn">Start motion</button>
        <button id="motionPaneClose" class="paneClose" title="Hide the motion pane" aria-label="Hide the motion pane">&raquo;</button>
      </div>
      <p class="err hidden" id="motionMsg"></p>
      <div class="row">
        <label>Detector</label>
        <select id="s_detector">
          <option value="grid">Cell grid (built in)</option>
          <option value="opencv">Object tracking (OpenCV)</option>
        </select>
      </div>
      <div class="row hidden" id="lightRow">
        <label class="check"><input id="s_lightgate" type="checkbox"> Reject lighting changes</label>
      </div>
      <div class="row">
        <label>Pre-roll buffer size, seconds</label>
        <input id="s_preroll" type="number" min="0" max="30" step="1" value="10">
      </div>
      <p class="hint" id="preRollHint"></p>
      <div class="row">
        <label>Post-motion recording, seconds</label>
        <input id="s_quiet" type="number" min="5" max="300" step="1" value="30">
      </div>
      <div class="row">
        <label>Sensitivity: <span id="v_level">85</span></label>
        <input id="s_level" type="range" min="0" max="100" step="1">
      </div>
      <div class="row" id="gridRow">
        <label>Grid count: <span id="v_grid">32</span></label>
        <input id="s_grid" type="range" min="4" max="160" step="1">
      </div>
      <h2>Activation zones</h2>
      <div class="actions">
        <button id="zoneAdd" class="secondary">Add</button>
        <button id="zoneClear" class="secondary hidden">Clear</button>
        <button id="zoneSave" class="secondary hidden">Save</button>
        <button id="zoneCancel" class="secondary hidden">Cancel</button>
      </div>
      <div class="zhdr"><span>ID</span><span>Object size: min / max</span><span></span></div>
      <p class="hint hidden" id="drawHint">Click on the video to place at least three points, then Save.</p>
      <div id="zoneList"><p class="hint">No zones yet.</p></div>
      <div class="actions dbgact"><button id="dbgToggle" class="secondary">Show debug</button></div>
    </div>
    <div class="panel hidden" id="loginForm">
      <h2>Log in</h2>
      <form id="loginFormEl" autocomplete="on">
      <div class="row">
        <label>Username</label>
        <input id="l_user" name="username" type="text" value="admin" autocomplete="username" spellcheck="false">
      </div>
      <div class="row">
        <label>Password</label>
        <input id="l_pass" name="password" type="password" autocomplete="current-password">
      </div>
      <button id="doLogin" type="submit">Log in</button>
      </form>
      <p id="loginErr" class="err"></p>
    </div>
  </div>
  <div class="foot" id="foot"></div>
</main>
<div class="modal hidden" id="dlHelpBox">
  <div class="mbox">
    <div class="actions">
      <h2>Problems downloading?</h2>
      <button id="dlHelpClose" class="paneClose" title="Close" aria-label="Close">&times;</button>
    </div>
    <p>The phone serves HTTPS with a self-signed certificate. Browsing works because you accepted the warning, but downloads do not work in some browsers unless you trust the certificate.</p>
    <p>Windows:</p>
    <p><code id="wCmd"></code></p>
    <p>macOS:</p>
    <p><code id="mCmd"></code></p>
    <p>Linux:</p>
    <p><code id="lCmd"></code></p>
    <p>Firefox downloads without trusting the cert but you can silence the warning at, Settings &rarr; Privacy &amp; Security &rarr; Certificates &rarr; View Certificates &rarr; Authorities &rarr; Import.</p>
    <p><button id="dlCertBtn" class="secondary">Download certificate</button></p>
    <p>Videos can be downloaded with curl using the url obtained from the download button:</p>
    <p><code>curl -k -u admin:PASSWORD -O https://andwebcam.local:8443/video/file/video-yyyymmdd-hhmmss.mp4</code></p>
  </div>
</div>
<script>
function el(id) { return document.getElementById(id); }
function post(path, obj) {
  return fetch(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(obj)
  }).then(function(r) { return r.json().catch(function(){ return {}; }); });
}
// Start/Stop streaming takes a moment to take effect too, so it gets the same
// acknowledgement as a camera setting even though it does not touch the camera
// directly.
function showsBusy(key) { return !!CAMERA_KEYS[key] || key === 'streaming'; }
// The red line under the buttons is for the rare things worth reading; it
// clears itself rather than sitting there looking important.
var actionTimer = null;
function setSetting(key, value) {
  var o = {}; o[key] = value;
  if (showsBusy(key)) { showBusy(); hideBusySoon(6000); }
  post('/api/settings', o).then(function(r) {
    if (r.ok === false) { alert('Not authorized'); hideBusy(); return; }
    if (showsBusy(key)) { hideBusySoon(1200); }
    setTimeout(refresh, 250);
  }).catch(function() { hideBusy(); });
}
var showingVideo = null;
// Identifies this page's stream so the server can drop a previous connection
// from the same tab when the video source is replaced.
var videoSrc = Math.random().toString(36).slice(2) + Date.now().toString(36);
var vidRetry = null;
var vidLoad = null;
var vidPoll = null;
var vidMisses = 0;
var vidStartedAt = 0;
var lastFrames = -1;
var lastFrameAt = 0;
// While the first frame is on its way the image element would otherwise show a
// broken icon and its alt text, so it is hidden behind a plain placeholder until
// a frame has actually been decoded (the load event is not delivered for
// multipart streams in every browser, so the decoded size is checked too).
function setLoading(on) {
  el('video').classList.toggle('loading', !!on);
  clearInterval(vidPoll);
  clearTimeout(vidLoad);
  if (on) {
    vidPoll = setInterval(function() {
      if (el('vid').naturalWidth > 0) { setLoading(false); }
    }, 150);
    // A stream that is enabled but has not produced anything for a long time is
    // better shown as an empty frame than as a permanent "Loading video...".
    vidLoad = setTimeout(function() { setLoading(false); }, 10000);
  } else {
    // The picture now has its real size, so the pan limits and cursor change.
    updatePan();
  }
}
function startVideo() {
  var img = el('vid');
  vidMisses = 0;
  vidStartedAt = Date.now();
  img.style.display = '';
  setLoading(true);
  // A multipart <img> does not always release its old connection when src is
  // replaced, so clear it and force a reflow before opening a new stream.
  img.removeAttribute('src');
  void img.offsetWidth;
  img.src = '/video?src=' + videoSrc + '&t=' + Date.now();
  el('stopped').classList.add('hidden');
}
function stopVideo() {
  clearTimeout(vidRetry);
  clearInterval(vidPoll);
  clearTimeout(vidLoad);
  vidMisses = 0;
  vidStartedAt = 0;
  var img = el('vid');
  img.removeAttribute('src');
  img.style.display = 'none';
  el('video').classList.remove('loading');
  el('stopped').classList.remove('hidden');
}
function applyVideo(s) {
  var want = !!s.streaming;
  if (showingVideo === want) { return; }
  showingVideo = want;
  if (want) { startVideo(); } else { stopVideo(); audioStop(); }
}
// A stream that stops delivering says nothing about it. A browser that lost the
// multipart boundary, or a connection that died while the machine was asleep,
// leaves an element that never decodes a frame and never fires an error, so the
// page can sit there with the stream enabled and show nothing for ever - and
// because the page already believes it is showing the stream, asking for it
// again changes nothing. Reloading the source is what stopping and starting did
// by hand, so that is what is done here once a few polls have seen no frame.
function checkVideo() {
  if (!vidStartedAt) { return; }
  // Give a fresh stream time to deliver its first frame; otherwise the first
  // few polls see no decoded image and open a second connection alongside it.
  if (Date.now() - vidStartedAt < 12000) { vidMisses = 0; return; }
  // naturalWidth stays set after the first frame, so watch the frame counter
  // from the phone instead. No frames for 20 s means the stream really died.
  if (lastFrameAt && Date.now() - lastFrameAt > 20000) { startVideo(); return; }
  if (el('vid').naturalWidth > 0) { vidMisses = 0; return; }
  if (++vidMisses >= 3) { startVideo(); }
}
// Coming back to the tab, or to the machine: the stream connection did not
// survive the time away and will never report an error, so it is replaced
// rather than trusted. A timer that did not run for a long time is what a
// suspended machine looks like, and a tab becoming visible is what a switch
// looks like; both want a fresh connection.
var lastPoll = Date.now();
document.addEventListener('visibilitychange', function() {
  if (!document.hidden && window.S && window.S.streaming) { startVideo(); }
});
// The stream can be cut by the network; reconnect instead of showing a dead image.
el('vid').onload = function() { setLoading(false); };
el('vid').onerror = function() {
  setLoading(true);
  if (window.S && window.S.streaming) {
    clearTimeout(vidRetry);
    vidRetry = setTimeout(startVideo, 1000);
  }
};

// ---- live sound ----------------------------------------------------------
// Raw 16 kHz mono PCM from /audio, queued into an AudioContext. Browsers only
// allow sound after a gesture, so it starts on the button and stays off until
// pressed, for every viewer.
var audioOn = false;
var audioCtx = null;
var audioNext = 0;
var audioAbort = null;
var audioCarry = new Uint8Array(0);
var audioToken = Math.random().toString(36).slice(2) + Date.now().toString(36);

function soundIcon() {
  el('sound').classList.toggle('on', audioOn);
  el('sound').title = audioOn ? 'Mute the camera' : 'Listen to the camera';
}

function audioQueue(pcm) {
  if (!audioCtx || !pcm.length) { return; }
  var buf = audioCtx.createBuffer(1, pcm.length, 16000);
  var ch = buf.getChannelData(0);
  for (var i = 0; i < pcm.length; i++) { ch[i] = pcm[i] / 32768; }
  var src = audioCtx.createBufferSource();
  src.buffer = buf;
  src.connect(audioCtx.destination);
  var now = audioCtx.currentTime;
  // Start a little ahead so the clock cannot overtake the schedule, and
  // resync if a slow link has built up a noticeable delay.
  if (audioNext < now + 0.05 || audioNext > now + 1.5) { audioNext = now + 0.12; }
  src.start(audioNext);
  audioNext += buf.duration;
}

function audioBytes(bytes) {
  var all = new Uint8Array(audioCarry.length + bytes.length);
  all.set(audioCarry);
  all.set(bytes, audioCarry.length);
  var n = all.length & ~1;
  audioCarry = all.subarray(n);
  if (!n) { return; }
  var pcm = new Int16Array(n / 2);
  for (var i = 0, j = 0; i < n; i += 2, j++) {
    var v = all[i] | (all[i + 1] << 8);
    pcm[j] = (v & 0x8000) ? v - 0x10000 : v;
  }
  audioQueue(pcm);
}

async function audioPull() {
  while (audioOn) {
    try {
      var res = await fetch('/audio?src=' + audioToken + '&t=' + Date.now(),
        { signal: audioAbort.signal, cache: 'no-store' });
      if (!res.ok || !res.body) { throw new Error('audio ' + res.status); }
      audioCarry = new Uint8Array(0);
      var reader = res.body.getReader();
      while (audioOn) {
        var r = await reader.read();
        if (r.done) { break; }
        audioBytes(r.value);
      }
    } catch (e) {
      if (!audioOn) { return; }
    }
    if (!audioOn) { return; }
    await new Promise(function(r) { setTimeout(r, 800); });
  }
}

function audioStart() {
  if (audioOn) { return; }
  var AC = window.AudioContext || window.webkitAudioContext;
  if (!AC) { return; }
  if (!audioCtx) { audioCtx = new AC(); }
  audioCtx.resume();
  audioOn = true;
  audioNext = 0;
  audioAbort = new AbortController();
  soundIcon();
  audioPull();
}

function audioStop() {
  if (!audioOn) { return; }
  audioOn = false;
  try { if (audioAbort) { audioAbort.abort(); } } catch (e) {}
  audioAbort = null;
  audioNext = 0;
  if (audioCtx) { try { audioCtx.suspend(); } catch (e) {} }
  soundIcon();
}

el('sound').onclick = function() { if (audioOn) { audioStop(); } else { audioStart(); } };
soundIcon();

// Scaling: fit the whole frame, fit the width, fit the height, or actual size.
// Anything larger than the viewing area can be dragged to pan around it.
var scaleMode = 'fit';
var panX = 0, panY = 0;
// Browser-side zoom on top of the chosen fit. It changes only what this
// browser shows; the phone's own digital zoom is a camera setting.
var zoom = 1;
var drag = null;
function scalePref(v) {
  try {
    if (v === undefined) { return localStorage.getItem('awcScale'); }
    localStorage.setItem('awcScale', v);
  } catch (e) {}
  return null;
}
function panLimits() {
  var img = el('vid'), box = el('video');
  return {
    x: Math.max(0, (img.offsetWidth * zoom - box.clientWidth) / 2),
    y: Math.max(0, (img.offsetHeight * zoom - box.clientHeight) / 2)
  };
}
function applyPan() {
  var t = zoom > 1 ? 'scale(' + zoom + ')' : '';
  if (panX || panY) { t = 'translate(' + panX + 'px,' + panY + 'px) ' + t; }
  el('vid').style.transform = t;
  placeZones();
}
function updatePan() {
  var l = panLimits();
  panX = Math.max(-l.x, Math.min(l.x, panX));
  panY = Math.max(-l.y, Math.min(l.y, panY));
  applyPan();
  el('video').classList.toggle('pannable', l.x > 1 || l.y > 1);
}
function applyScale() {
  var box = el('video');
  box.classList.remove('fitw', 'fith', 'oneone');
  if (scaleMode === 'w') { box.classList.add('fitw'); }
  if (scaleMode === 'h') { box.classList.add('fith'); }
  if (scaleMode === '1') { box.classList.add('oneone'); }
  var b = document.querySelectorAll('#scales button');
  for (var i = 0; i < b.length; i++) {
    b[i].classList.toggle('on', b[i].getAttribute('data-scale') === scaleMode);
  }
  panX = 0;
  panY = 0;
  zoom = 1;
  updatePan();
}
var scaleBtns = document.querySelectorAll('#scales button');
for (var i = 0; i < scaleBtns.length; i++) {
  scaleBtns[i].onclick = function() {
    scaleMode = this.getAttribute('data-scale');
    scalePref(scaleMode);
    applyScale();
  };
}
el('vid').ondragstart = function() { return false; };
el('video').addEventListener('pointerdown', function(e) {
  var l = panLimits();
  // The recording player sits on top of the picture; dragging there is its
  // business, not panning the stream behind it.
  if (drawing || (l.x < 1 && l.y < 1) || !el('stopped').classList.contains('hidden') ||
      !el('recPlayerOverlay').classList.contains('hidden')) { return; }
  drag = { x: e.clientX, y: e.clientY, px: panX, py: panY };
  el('video').classList.add('grabbing');
  try { el('video').setPointerCapture(e.pointerId); } catch (err) {}
  e.preventDefault();
});
el('video').addEventListener('pointermove', function(e) {
  if (!drag) { return; }
  var l = panLimits();
  panX = Math.max(-l.x, Math.min(l.x, drag.px + (e.clientX - drag.x)));
  panY = Math.max(-l.y, Math.min(l.y, drag.py + (e.clientY - drag.y)));
  applyPan();
});
function endDrag() {
  drag = null;
  el('video').classList.remove('grabbing');
}
el('video').addEventListener('pointerup', endDrag);
el('video').addEventListener('pointercancel', endDrag);
// The scroll wheel zooms the picture around the pointer, from the whole frame
// in; dragging is still how the enlarged part is moved around. Every wheel
// event over the picture is swallowed, zooming or not: once the whole frame
// is back there is nothing to scroll to, and the page under it must not
// start moving. Inside the recording player the wheel belongs to the player.
el('video').addEventListener('wheel', function(e) {
  if (!el('recPlayerOverlay').classList.contains('hidden') ||
      !el('stopped').classList.contains('hidden')) { return; }
  e.preventDefault();
  var box = el('video');
  var unit = e.deltaMode === 1 ? 16 : (e.deltaMode === 2 ? box.clientHeight : 1);
  var dy = e.deltaY * unit;
  if (!dy) { return; }
  var z = Math.max(1, Math.min(12, zoom * Math.exp(-dy * 0.0015)));
  if (z === zoom) { return; }
  var r = box.getBoundingClientRect();
  var cx = r.left + r.width / 2, cy = r.top + r.height / 2;
  // Keep the point under the pointer where it is: the image moves by the
  // difference the scale change would otherwise make to it.
  panX += (zoom - z) * (e.clientX - cx - panX) / zoom;
  panY += (zoom - z) * (e.clientY - cy - panY) / zoom;
  zoom = z;
  updatePan();
}, { passive: false });
el('vid').addEventListener('load', function() { updatePan(); drawZones(); });
window.addEventListener('resize', function() { updatePan(); drawZones(); });
// Camera changes take a moment to show up in the stream and there is no
// dependable signal for exactly when they do, so show a spinner from the moment
// the control is used until shortly after the phone acknowledges it.
var CAMERA_KEYS = { facing:1, resolution:1, fps:1, quality:1, zoom:1, orientation:1, torch:1 };
var busyTimer = null;
function showBusy(text) {
  el('busy').classList.remove('hidden');
  el('busyText').textContent = text || 'Applying...';
  el('video').classList.add('applying');
}
function hideBusy() {
  clearTimeout(busyTimer);
  el('busy').classList.add('hidden');
  el('busy').classList.remove('err', 'note');
  el('video').classList.remove('applying');
}
// A plain note in the same chip, with no spinner: nothing is being applied.
function showBusyNote(text) {
  clearTimeout(busyTimer);
  el('busy').classList.remove('hidden', 'err');
  el('busy').classList.add('note');
  el('busyText').textContent = text;
  el('video').classList.remove('applying');
  busyTimer = setTimeout(hideBusy, 3000);
}
// A failure is shown in the same chip, because the snapshot button is in the
// header and view-only users have no settings panel to write into.
function showBusyError(text) {
  clearTimeout(busyTimer);
  el('busy').classList.remove('hidden');
  el('busy').classList.add('err');
  el('busyText').textContent = text;
  el('video').classList.remove('applying');
  busyTimer = setTimeout(hideBusy, 5000);
}
function hideBusySoon(ms) {
  clearTimeout(busyTimer);
  busyTimer = setTimeout(hideBusy, ms);
}
// The Status banner item. While a recording runs - by hand or from motion -
// a red record dot and the elapsed time join the state, and a once-a-second
// ticker keeps the clock moving between status polls.
function updateStatusText(s) {
  var st = s.locked ? 'locked'
    : (!s.streaming ? 'streaming off' : (s.cameraActive ? 'streaming' : 'idle (no viewers)'));
  if (s.motion) { st += ', motion on'; }
  if (s.recording && s.recStart) {
    st += ' <span class="rec">&#9679; ' + recFmtElapsed(Date.now() - s.recStart) + '</span>';
  }
  el('i_state').innerHTML = st;
  // A tab says when a recording is running, so one left in the background is
  // recognisable without coming back to the page. A title is plain text, so
  // the only way to be red and bigger than the name is the emoji itself.
  document.title = 'andWebCam' + (s.recording ? ' \uD83D\uDD34' : '');
}

function recFmtElapsed(ms) {
  var t = Math.max(0, Math.floor(ms / 1000));
  var h = Math.floor(t / 3600);
  var m = Math.floor((t % 3600) / 60);
  var s = t % 60;
  var mm = (m < 10 ? '0' : '') + m;
  var ss = (s < 10 ? '0' : '') + s;
  return h ? h + ':' + mm + ':' + ss : mm + ':' + ss;
}

setInterval(function() {
  var s = window.S;
  if (s && s.recording && s.recStart) { updateStatusText(s); }
}, 1000);

var certMsgHold = 0;
function certText(c) {
  if (c.busy) { return 'Renewing certificate...'; }
  if (!c.enabled && !c.ddnsEnabled) { return 'Both certificate and DuckDNS updates are off.'; }
  if (!c.enabled) { return 'Let\'s Encrypt is off.'; }
  if (!c.ddnsEnabled) { return 'DuckDNS updates are off.'; }
  if (c.error) { return c.error; }
  var ci = c.cert || {};
  if (ci.valid) {
    return 'Certificate for ' + (ci.domain || c.domain) + ', valid until ' +
      new Date(ci.notAfter).toLocaleDateString();
  }
  return c.domain ? 'No certificate for ' + c.domain + ' yet.' : 'No certificate yet.';
}
function updateCert(c) {
  if (document.activeElement !== el('s_cenable')) { el('s_cenable').checked = c.enabled !== false; }
  if (document.activeElement !== el('s_ddnsenable')) { el('s_ddnsenable').checked = c.ddnsEnabled !== false; }
  var certOnly = ['s_cmethod', 's_cstage', 's_cport', 's_pport', 'certIssue'];
  for (var j = 0; j < certOnly.length; j++) { el(certOnly[j]).disabled = c.enabled === false; }
  el('s_cip').disabled = c.ddnsEnabled === false;
  if (document.activeElement !== el('s_cdom')) { el('s_cdom').value = c.domain || ''; }
  if (document.activeElement !== el('s_cmethod')) { el('s_cmethod').value = c.method || 'dns-01'; }
  if (document.activeElement !== el('s_cip')) { el('s_cip').value = c.publish || 'lan'; }
  if (document.activeElement !== el('s_cstage')) { el('s_cstage').checked = !!c.staging; }
  if (document.activeElement !== el('s_cport')) { el('s_cport').value = c.acmePort || 8080; }
  if (document.activeElement !== el('s_pport')) { el('s_pport').value = c.publicPort || 8444; }
  el('s_ctok').placeholder = c.hasToken ? 'Saved - leave blank to keep' : 'DuckDNS token';
  if (Date.now() > certMsgHold) {
    el('certMsg').textContent = certText(c);
    el('certMsg').style.color = c.error ? '#f66' : '#888';
  }
  el('certIssue').disabled = c.enabled === false || !!c.busy;
  el('certIssue').textContent = c.busy ? 'Renewing...' : 'Renew certificate';
}

// ---- Upload recordings ----------------------------------------------------
// The fingerprint a test just saw, held only until the operator trusts it.
var upTrustFingerprint = '';
function upText(u) {
  if (!u.enabled) { return 'Upload is off.'; }
  var bits = [];
  if (u.uploading) { bits.push('Uploading ' + u.uploading + '.'); }
  if (u.pausedBattery) { bits.push('Paused: battery is below 20%.'); }
  var pend = [];
  if (u.pendingStills) { pend.push(u.pendingStills + ' still' + (u.pendingStills === 1 ? '' : 's')); }
  if (u.pendingVideos) { pend.push(u.pendingVideos + ' video' + (u.pendingVideos === 1 ? '' : 's')); }
  if (pend.length) { bits.push('Waiting: ' + pend.join(' and ') + '.'); }
  else if (!u.uploading) { bits.push('Everything is uploaded.'); }
  if (u.lastError) { bits.push(u.lastError); }
  else if (u.lastSuccess) { bits.push('Last upload ' + new Date(u.lastSuccess).toLocaleString() + '.'); }
  return bits.join(' ');
}
// Show only the credential the chosen method uses, and only the cleanup
// fields when cleanup is on. Month needs Year, Day needs Month.
function upSyncRows() {
  var useKey = el('s_upauth').value !== 'password';
  var pass = document.querySelectorAll('.up-pass');
  for (var i = 0; i < pass.length; i++) { pass[i].classList.toggle('hidden', useKey); }
  var key = document.querySelectorAll('.up-key');
  for (var j = 0; j < key.length; j++) { key[j].classList.toggle('hidden', !useKey); }
  el('s_upmonth').disabled = !el('s_upyear').checked;
  el('s_upday').disabled = !el('s_upyear').checked || !el('s_upmonth').checked;
  var retain = el('s_upretain').checked;
  var rr = document.querySelectorAll('.up-retain');
  for (var k = 0; k < rr.length; k++) { rr[k].classList.toggle('hidden', !retain); }
}
function updateUpload(u) {
  if (document.activeElement !== el('s_upenable')) { el('s_upenable').checked = !!u.enabled; }
  if (document.activeElement !== el('s_uphost')) { el('s_uphost').value = u.host || ''; }
  if (document.activeElement !== el('s_upport')) { el('s_upport').value = u.port || 22; }
  if (document.activeElement !== el('s_upuser')) { el('s_upuser').value = u.user || ''; }
  if (document.activeElement !== el('s_upauth')) { el('s_upauth').value = u.auth || 'key'; }
  if (document.activeElement !== el('s_updir')) { el('s_updir').value = u.dir || ''; }
  if (document.activeElement !== el('s_upvideo')) { el('s_upvideo').checked = u.videos !== false; }
  if (document.activeElement !== el('s_upstill')) { el('s_upstill').checked = u.stills !== false; }
  if (document.activeElement !== el('s_uprate')) { el('s_uprate').value = u.rateKbps || 0; }
  if (document.activeElement !== el('s_upyear')) { el('s_upyear').checked = !!u.subdirYear; }
  if (document.activeElement !== el('s_upmonth')) { el('s_upmonth').checked = !!u.subdirMonth; }
  if (document.activeElement !== el('s_upday')) { el('s_upday').checked = !!u.subdirDay; }
  if (document.activeElement !== el('s_upretain')) { el('s_upretain').checked = !!u.retainEnabled; }
  if (document.activeElement !== el('s_updays')) { el('s_updays').value = u.retainDays || 0; }
  if (document.activeElement !== el('s_upgb')) { el('s_upgb').value = u.retainGb || 0; }
  if (!el('s_uppass').value) {
    el('s_uppass').placeholder = u.hasPassword ? 'Saved - leave blank to keep' : 'Password';
  }
  if (!el('s_upkey').value) {
    el('s_upkey').placeholder = u.hasKey ? 'Saved - leave blank to keep' : '-----BEGIN OPENSSH PRIVATE KEY-----';
  }
  if (!el('s_upphrase').value) {
    el('s_upphrase').placeholder = u.hasPassphrase ? 'Saved - leave blank to keep' : 'Key passphrase (blank if none)';
  }
  upSyncRows();
  el('v_upstatus').textContent = upText(u);
  el('v_upstatus').style.color = u.lastError ? '#f66' : (u.pausedBattery ? '#fa0' : '#888');
  el('v_uphostkey').classList.toggle('hidden', !upTrustFingerprint);
  el('upTrust').classList.toggle('hidden', !upTrustFingerprint);
}
el('s_upauth').onchange = upSyncRows;
el('s_upyear').onchange = upSyncRows;
el('s_upmonth').onchange = upSyncRows;
el('s_upretain').onchange = upSyncRows;
el('upSave').onclick = function() {
  var o = {
    uploadEnabled: el('s_upenable').checked,
    uploadHost: el('s_uphost').value.trim(),
    uploadPort: el('s_upport').value,
    uploadUser: el('s_upuser').value.trim(),
    uploadAuth: el('s_upauth').value,
    uploadDir: el('s_updir').value.trim(),
    uploadVideos: el('s_upvideo').checked,
    uploadStill: el('s_upstill').checked,
    uploadRateKbps: el('s_uprate').value,
    uploadSubdirYear: el('s_upyear').checked,
    uploadSubdirMonth: el('s_upmonth').checked,
    uploadSubdirDay: el('s_upday').checked,
    uploadRetainEnabled: el('s_upretain').checked,
    uploadRetainDays: el('s_updays').value,
    uploadRetainGb: el('s_upgb').value
  };
  // A blank secret means "keep the saved one", so it is never sent as empty.
  var pass = el('s_uppass').value;
  var key = el('s_upkey').value;
  var phrase = el('s_upphrase').value;
  if (pass) { o.uploadPassword = pass; }
  if (key) { o.uploadPrivateKey = key; }
  if (phrase) { o.uploadPassphrase = phrase; }
  var b = this;
  b.disabled = true;
  post('/api/settings', o).then(function(r) {
    b.disabled = false;
    if (r.ok === false) {
      el('v_upstatus').textContent = 'Not authorized';
      el('v_upstatus').style.color = '#f66';
      return;
    }
    el('s_uppass').value = '';
    el('s_upkey').value = '';
    el('s_upphrase').value = '';
    el('v_upstatus').textContent = 'Saved.';
    el('v_upstatus').style.color = '#888';
    setTimeout(refresh, 300);
  }).catch(function() { b.disabled = false; });
};
el('upTest').onclick = function() {
  var b = this;
  b.disabled = true;
  el('v_upstatus').textContent = 'Connecting...';
  el('v_upstatus').style.color = '#888';
  post('/api/upload/test', {}).then(function(r) {
    b.disabled = false;
    if (r.ok) {
      upTrustFingerprint = '';
      el('upTrust').classList.add('hidden');
      el('v_upstatus').textContent = r.message || 'Connected.';
      el('v_upstatus').style.color = '#888';
      el('v_uphostkey').classList.add('hidden');
    } else {
      if (r.needTrust && r.fingerprint) {
        upTrustFingerprint = r.fingerprint;
        el('upTrust').classList.remove('hidden');
        el('v_uphostkey').textContent = 'Host key ' + upTrustFingerprint +
          '. Trust it only if it matches the server.';
      }
      el('v_upstatus').textContent = r.error || 'Connection failed.';
      el('v_upstatus').style.color = '#f66';
    }
  }).catch(function() {
    b.disabled = false;
    el('v_upstatus').textContent = 'Connection failed.';
    el('v_upstatus').style.color = '#f66';
  });
};
el('upTrust').onclick = function() {
  var b = this;
  var fp = upTrustFingerprint;
  if (!fp) { return; }
  b.disabled = true;
  post('/api/upload/trust', { fingerprint: fp }).then(function(r) {
    b.disabled = false;
    if (!r.ok) {
      el('v_upstatus').textContent = r.error || 'Could not trust the host key.';
      el('v_upstatus').style.color = '#f66';
      return;
    }
    upTrustFingerprint = '';
    el('upTrust').classList.add('hidden');
    el('v_uphostkey').textContent = '';
    el('v_uphostkey').classList.add('hidden');
    el('upTest').click();
  }).catch(function() { b.disabled = false; });
};
el('upNow').onclick = function() {
  var b = this;
  b.disabled = true;
  post('/api/upload/now', {}).then(function() {
    setTimeout(function() { b.disabled = false; refresh(); }, 800);
  }).catch(function() { b.disabled = false; });
};

// A password manager sees a write to a password input as a possible password
// change. Only write these fields when the value really changed, and never
// while the user is typing in one.
function setSecretValue(id, value) {
  var e = el(id);
  if (document.activeElement !== e && e.value !== value) { e.value = value; }
}

function refresh() {
  fetch('/api/status').then(function(r) { return r.json(); }).then(function(s) {
    var now = Date.now();
    var gap = now - lastPoll;
    lastPoll = now;
    window.S = s;
    el('who').textContent = s.admin ? 'admin' : (s.anonView ? 'view-only' : 'locked');
    el('who').className = 'badge ' + (s.admin ? '' : (s.anonView ? 'anon' : 'locked'));
    el('who').title = s.auth ? 'Signed in with ' + s.auth : '';
    updateStatusText(s);
    var pr = s.preRoll || 0;
    el('recBufferHint').textContent = pr > 0
      ? 'Recording includes a ' + pr + '-second pre-roll buffer'
      : 'No pre-roll buffer';
    el('i_video').textContent = (s.width || '?') + 'x' + (s.height || '?') +
      ' · ' + (s.fpsActive || 0) + '/' + (s.fps || '?') + ' fps · ' +
      (s.facing === 'back' ? 'rear' : (s.facing === 'front' ? 'front' : (s.facing || '?')));
    el('i_batt').textContent = s.battery == null ? '-'
      : s.battery + '%' + (s.charging ? ' charging' : '') +
        (typeof s.batteryTemp === 'number' ? ', ' + Math.round(s.batteryTemp) + '\u00B0C' : '');
    el('i_view').textContent = (s.clients || 0);
    applyVideo(s);
    // A poll that was due long ago means the machine was suspended, and the
    // stream connection went with it: nothing about the element says so.
    if (gap > 10000 && s.streaming) { startVideo(); }
    if (typeof s.frames === 'number' && s.frames !== lastFrames) {
      lastFrames = s.frames;
      lastFrameAt = Date.now();
    }
    if (s.streaming && !s.locked) { checkVideo(); }
    if (s.locked) {
      // Signed out: there is no stream to announce, only the way back in.
      el('stopped').classList.add('hidden');
      el('loginForm').classList.remove('hidden');
    }

    el('foot').textContent = 'andWebCam ' + (s.version || '?') + (s.build ? ' · ' + s.build : '');
    el('loginBtn').classList.toggle('hidden', !!s.admin);
    el('logoutBtn').classList.toggle('hidden', !s.admin);
    // View-only users may save a frame too: the server already allows them.
    el('snap').classList.toggle('hidden', !s.admin && !s.anonView);
    // Sound is offered only when the phone says it may be heard; the button
    // is the gesture the browser's autoplay rule needs, so it is never
    // started automatically.
    var canHear = !!(s.audio && s.audio.enabled && s.audio.available) &&
      s.streaming && !s.locked;
    el('sound').classList.toggle('hidden', !canHear);
    if (!canHear) { audioStop(); }
    applyPane();
    if (!s.admin) { return; }

    // Not while a click is still waiting for its answer, or the poll would
    // undo the "Starting.../Stopping..." label.
    if (!el('toggle').disabled) {
      el('toggle').textContent = s.streaming ? 'Stop streaming' : 'Start streaming';
    }
    // Restarting needs device owner; without it there is nothing the button
    // could do, so it is not offered.
    el('reboot').classList.toggle('hidden', !s.canReboot);
    // The footer already carries the version, so the post-update note is
    // only useful while an update is actually being driven from this page.
    if (el('s_res').options.length !== (s.resolutions || []).length) {
      el('s_res').innerHTML = '';
      (s.resolutions || []).forEach(function(x) { var o = document.createElement('option'); o.value = x; o.textContent = x; el('s_res').appendChild(o); });
    }
    if (el('s_fps').options.length !== (s.fpsOptions || []).length) {
      el('s_fps').innerHTML = '';
      (s.fpsOptions || []).forEach(function(x) { var o = document.createElement('option'); o.value = x; o.textContent = x; el('s_fps').appendChild(o); });
    }
    if (document.activeElement !== el('s_facing')) { el('s_facing').value = s.facing || 'back'; }
    if (document.activeElement !== el('s_res')) { el('s_res').value = (s.width || '') + 'x' + (s.height || ''); }
    if (document.activeElement !== el('s_scale')) { el('s_scale').value = String(s.streamScale || 50); }
    if (document.activeElement !== el('s_fps')) { el('s_fps').value = String(s.fps || 15); }
    if (document.activeElement !== el('s_q')) { el('s_q').value = s.quality || 80; el('v_q').textContent = s.quality || 80; }
    if (document.activeElement !== el('s_zoom')) { el('s_zoom').max = String(s.maxZoom || 4); el('s_zoom').value = s.zoom || 1; el('v_zoom').textContent = Math.round((s.zoom || 1) * 10) / 10; }
    if (document.activeElement !== el('s_orient')) { el('s_orient').value = String(s.orientation || 0); }
    if (document.activeElement !== el('s_name')) { el('s_name').value = s.serviceName || 'andwebcam'; }
    el('v_host').textContent = el('s_name').value || 'NAME';
    if (document.activeElement !== el('s_port')) { el('s_port').value = s.port || 8443; }
    if (document.activeElement !== el('s_torch')) { el('s_torch').checked = !!s.torch && !!s.torchAvailable; }
    el('s_torch').disabled = !s.torchAvailable;
    if (document.activeElement !== el('s_anon')) { el('s_anon').checked = !!s.anonView; }
    if (document.activeElement !== el('auto')) { el('auto').checked = !!s.autoStartStreaming; }
    if (document.activeElement !== el('s_mdns')) { el('s_mdns').checked = s.mdnsEnabled !== false; }
    if (document.activeElement !== el('s_audio')) { el('s_audio').checked = !!(s.audio && s.audio.enabled); }
    if (document.activeElement !== el('s_adminpath')) { el('s_adminpath').value = s.adminPath || ''; }
    var host = s.host || ((s.serviceName || 'andwebcam') + '.local');
    el('s_adminpath').placeholder = 'e.g. admin for ' + host + '/admin';
    var pf = s.publicFeed || {};
    if (document.activeElement !== el('s_puburl')) { el('s_puburl').value = pf.url || ''; }
    setSecretValue('s_pubtoken', pf.token || '');
    setSecretValue('s_pubpass', pf.viewerPassword || '');
    el('v_pubstatus').textContent = !pf.url ? 'Disabled.' :
      (pf.connected ? ('Connected as ' + (pf.id || 'guest') + '.') :
        ('Not connected' + (pf.error ? ': ' + pf.error : '') + '.'));
    updateCert(s.cert || {});
    updateUpload(s.upload || {});
  }).catch(function() {
    el('i_state').textContent = 'unreachable';
  });
}
// The same restart the phone's own screen offers: a fresh pass through the
// service's startup, which fixes states like a camera the framework has
// stopped trusting. The answer comes before the restart runs.
el('doRestart').onclick = function() {
  var b = this;
  b.disabled = true;
  b.textContent = 'Restarting...';
  post('/api/service/restart', {}).then(function() {
    setTimeout(function() {
      b.disabled = false;
      b.textContent = 'Restart service';
    }, 4000);
  }).catch(function() {
    b.disabled = false;
    b.textContent = 'Restart service';
  });
};
el('s_facing').onchange = function() { setSetting('facing', this.value); };
el('s_res').onchange = function() {
  // Zones are drawn for the aspect ratio they were made in: a resolution
  // with a different one invalidates them, so say so before it happens.
  var s = window.S || {};
  if ((s.motionZones || 0) > 0 && s.motionAspect) {
    var parts = this.value.split('x');
    var newA = (parseFloat(parts[0]) / parseFloat(parts[1])) || 0;
    if (newA && Math.abs(s.motionAspect - newA) / Math.max(s.motionAspect, newA) > 0.01) {
      if (!confirm('This resolution has a different aspect ratio: the ' + s.motionZones +
          ' drawn zone' + (s.motionZones === 1 ? '' : 's') + ' will be cleared. Continue?')) {
        this.value = s.width + 'x' + s.height;
        return;
      }
    }
  }
  setSetting('resolution', this.value);
};
el('s_fps').onchange = function() { setSetting('fps', this.value); };
el('s_scale').onchange = function() { setSetting('streamScale', this.value); };
el('s_q').oninput = function() { el('v_q').textContent = this.value; };
el('s_name').oninput = function() { el('v_host').textContent = this.value || 'NAME'; };
el('s_q').onchange = function() { setSetting('quality', this.value); };
el('s_zoom').oninput = function() { el('v_zoom').textContent = Math.round(parseFloat(this.value) * 10) / 10; };
el('s_zoom').onchange = function() { setSetting('zoom', this.value); };
el('s_orient').onchange = function() { setSetting('orientation', this.value); };
el('s_torch').onchange = function() { setSetting('torch', this.checked); };
el('s_anon').onchange = function() { setSetting('anonView', this.checked); };
el('auto').onchange = function() { setSetting('autoStartStreaming', this.checked); };
el('s_mdns').onchange = function() { setSetting('mdnsEnabled', this.checked); };
el('s_audio').onchange = function() { setSetting('audioEnabled', this.checked); };
el('s_adminpath').onchange = function() { setSetting('adminPath', this.value); };
el('s_puburl').onchange = function() { setSetting('publicFeedUrl', this.value); };
el('s_pubtoken').onchange = function() { setSetting('publicFeedToken', this.value); };
el('s_pubpass').onchange = function() { setSetting('viewerPassword', this.value); };
function certToggle(key, value) {
  var o = {}; o[key] = value;
  post('/api/cert/save', o).then(function() { setTimeout(refresh, 300); });
}
el('s_cenable').onchange = function() { certToggle('enabled', this.checked); };
el('s_ddnsenable').onchange = function() { certToggle('ddnsEnabled', this.checked); };
el('certSave').onclick = function() {
  var o = {
    domain: el('s_cdom').value,
    method: el('s_cmethod').value,
    publish: el('s_cip').value,
    staging: el('s_cstage').checked,
    acmePort: el('s_cport').value,
    publicPort: el('s_pport').value
  };
  var t = el('s_ctok').value;
  if (t) { o.token = t; }
  var b = this;
  b.disabled = true;
  post('/api/cert/save', o).then(function() {
    el('s_ctok').value = '';
    certMsgHold = Date.now() + 2500;
    el('certMsg').textContent = 'Saved.';
    b.disabled = false;
    refresh();
  }).catch(function() { b.disabled = false; });
};
el('certIssue').onclick = function() {
  el('certMsg').textContent = 'Renewing certificate...';
  post('/api/cert/issue', {}).then(function(r) {
    if (r.ok === false) { el('certMsg').textContent = 'Not authorized'; }
    setTimeout(refresh, 500);
  });
};
// The button says what it will do straight away (and refuses a second click)
// rather than waiting for the answer, which takes a moment on a busy phone.
el('toggle').onclick = function() {
  var on = !(window.S && window.S.streaming);
  var btn = el('toggle');
  var was = btn.textContent;
  btn.disabled = true;
  btn.textContent = on ? 'Starting...' : 'Stopping...';
  showBusy();
  hideBusySoon(6000);
  post('/api/settings', { streaming: on }).then(function(r) {
    btn.disabled = false;
    if (r.ok === false) {
      btn.textContent = was;
      hideBusy();
      alert('Not authorized');
      return;
    }
    hideBusySoon(1200);
    setTimeout(refresh, 250);
  }).catch(function() {
    btn.disabled = false;
    btn.textContent = was;
    hideBusy();
  });
};
function actionMsg(text) {
  el('actionMsg').textContent = text;
  clearTimeout(actionTimer);
  if (text) { actionTimer = setTimeout(function() { el('actionMsg').textContent = ''; }, 5000); }
}
el('reboot').onclick = function() {
  if (!confirm('Restart the phone now?')) { return; }
  actionMsg('Rebooting...');
  post('/api/reboot', {}).then(function(r) {
    if (r.ok === false) { actionMsg(r.error || 'Reboot failed'); }
  });
};
// A snapshot is the frame as the camera is configured right now: the phone
// sends a JPEG at the current resolution, not a scaling of what is on screen.
// Where the browser can offer a real save dialog it is asked for before the
// request, while the click still counts as the user gesture it requires.
function snapName() {
  var d = new Date();
  function p(n) { return (n < 10 ? '0' : '') + n; }
  return 'andWebCam-' + d.getFullYear() + p(d.getMonth() + 1) + p(d.getDate()) + '-' +
    p(d.getHours()) + p(d.getMinutes()) + p(d.getSeconds()) + '.jpg';
}
function downloadBlob(blob, name) {
  var url = URL.createObjectURL(blob);
  var a = document.createElement('a');
  a.href = url;
  a.download = name;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(function() { URL.revokeObjectURL(url); }, 5000);
}
function grabSnapshot(name, handle) {
  var btn = el('snap');
  btn.disabled = true;
  showBusy('Taking snapshot...');
  hideBusySoon(15000);
  fetch('/snapshot', { cache: 'no-store' }).then(function(r) {
    if (r.ok) { return r.blob(); }
    if (r.status === 401) { throw new Error('not logged in'); }
    if (r.status === 503) { throw new Error('the camera produced no frame'); }
    throw new Error('request failed (' + r.status + ')');
  }).then(function(blob) {
    if (!handle) { downloadBlob(blob, name); return; }
    return handle.createWritable().then(function(w) {
      return w.write(blob).then(function() { return w.close(); });
    });
  }).then(function() {
    hideBusy();
  }).catch(function(e) {
    showBusyError('Snapshot failed: ' + (e && e.message ? e.message : 'unknown error'));
  }).then(function() {
    btn.disabled = false;
  });
}
el('snap').onclick = function() {
  if (el('snap').disabled) { return; }
  // Nothing to photograph while streaming is stopped - and opening the camera
  // just for this produced a black first frame, which is worse than a note.
  if (!(window.S && window.S.streaming)) {
    showBusyNote('Turn streaming on to take a snapshot');
    return;
  }
  var name = snapName();
  var pick = null;
  if (window.showSaveFilePicker) {
    try {
      pick = window.showSaveFilePicker({
        suggestedName: name,
        types: [{ description: 'JPEG image', accept: { 'image/jpeg': ['.jpg', '.jpeg'] } }]
      });
    } catch (e) { pick = null; }
  }
  if (!pick) { grabSnapshot(name, null); return; }
  pick.then(function(h) { grabSnapshot(name, h); }).catch(function(e) {
    // Cancelling the dialog is not an error, and no picture was taken.
    if (e && (e.name === 'AbortError' || e.name === 'NotAllowedError')) { return; }
    grabSnapshot(name, null);
  });
};
el('apply').onclick = function() {
  post('/api/settings', { serviceName: el('s_name').value, port: el('s_port').value }).then(function(r) {
    if (r.ok === false) { alert('Not authorized'); }
  });
};
el('pwset').onclick = function() {
  var p = el('p_new').value;
  if (p.length < 4) { el('pwmsg').textContent = 'Too short'; return; }
  post('/api/password', { password: p }).then(function(r) {
    el('pwmsg').textContent = r.ok ? 'Password changed.' : 'Failed.';
    el('p_new').value = '';
    setTimeout(refresh, 300);
  });
};
// Software update. The APK is sent as the raw body of POST /api/update, which
// is also how to do it from a script (curl --data-binary @app.apk).
// The install replaces this app, so the phone stops answering for a few
// seconds; the page waits for the build id to change and then reloads itself.
var updateBusy = false;
function updateMsg(t) { el('updmsg').textContent = t; }
el('apk').onchange = function() {
  if (!updateBusy && this.files.length) { updateMsg(this.files[0].name); }
};
el('doUpdate').onclick = function() {
  if (updateBusy) { return; }
  var f = el('apk').files[0];
  if (!f) { updateMsg('Choose an APK file first.'); return; }
  if (!/\.apk$/i.test(f.name) && f.type !== 'application/vnd.android.package-archive') {
    if (!confirm('"' + f.name + '" does not look like an APK. Send it anyway?')) { return; }
  }
  if (!confirm('Install ' + f.name + ' on the phone?')) { return; }
  var b = el('doUpdate');
  var before = ((window.S && window.S.build) || '') + '|' + ((window.S && window.S.version) || '');
  updateBusy = true;
  b.disabled = true;
  b.textContent = 'Uploading...';
  updateMsg('Uploading ' + f.name + ' (' + Math.round(f.size / 1024) + ' kB)...');
  fetch('/api/update', {
    method: 'POST',
    headers: { 'Content-Type': 'application/vnd.android.package-archive' },
    body: f
  }).then(function(r) { return r.json().catch(function() { return {}; }); })
    .then(function(r) {
      if (!r.ok) {
        updateBusy = false; b.disabled = false; b.textContent = 'Update software';
        updateMsg(r.error || 'The update was refused.');
        return;
      }
      b.textContent = 'Installing...';
      updateMsg(r.message || 'Installing...');
      var tries = 0;
      var went = false;   // the phone stopped answering: it is being replaced
      var t = setInterval(function() {
        tries++;
        fetch('/api/status').then(function(x) { return x.json(); }).then(function(s) {
          var now = (s.build || '') + '|' + (s.version || '');
          // The app is back: it has been replaced, whether or not the build
          // id changed (rebuilding the same commit does not change it).
          if (s.build && (now !== before || went)) { clearInterval(t); location.reload(); }
          went = false;
        }).catch(function() { went = true; });
        if (tries > 60) {
          clearInterval(t);
          updateBusy = false; b.disabled = false; b.textContent = 'Update software';
          updateMsg('No answer from the phone. Reload the page to see how it went.');
          setTimeout(refresh, 500);
        }
      }, 3000);
    })
    .catch(function() {
      updateBusy = false; b.disabled = false; b.textContent = 'Update software';
      updateMsg('The upload did not finish. Check that the phone is still reachable.');
    });
};
// The panes share one slot next to the video: opening one closes the others
// and the choice lasts for the page: logging in or reloading always lands
// on the settings pane, however the last visit ended.
var PANES = { paneToggle: 'settings', recPaneToggle: 'recording', motionPaneToggle: 'motion' };
var PANE_TITLES = { settings: 'the settings pane', recording: 'the recording pane', motion: 'the motion pane' };
var pane = 'settings';
var debugOpen = false;
function applyPane() {
  var admin = !!(window.S && window.S.admin);
  var open = pane;
  for (var btn in PANES) {
    var p = PANES[btn];
    var b = el(btn);
    b.classList.toggle('hidden', !admin);
    var isOpen = admin && open === p;
    b.title = (isOpen ? 'Hide ' : 'Show ') + PANE_TITLES[p];
    b.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
  }
  el('admin').classList.toggle('hidden', !(admin && open === 'settings'));
  el('recPane').classList.toggle('hidden', !(admin && open === 'recording'));
  el('motionPane').classList.toggle('hidden', !(admin && open === 'motion'));
  el('motionDebugWrap').classList.toggle('hidden', !(admin && open === 'motion' && debugOpen));
  // The recording pane polls its own list while it is open, and the player
  // does not keep running behind a closed one. The motion pane polls the
  // zone levels the same way.
  if (admin && open === 'recording') {
    if (!recPoll) {
      recPoll = setInterval(recPollTick, 2500);
      recRefresh();
    }
  } else if (recPoll) {
    clearInterval(recPoll);
    recPoll = null;
    recStopPlayer();
  }
  if (admin && open === 'motion') {
    if (!motionPoll) {
      motionPoll = setInterval(motionTick, 400);
      motionTick();
    }
    previewActive = true;
    drawZones();
  } else {
    if (motionPoll) {
      clearInterval(motionPoll);
      motionPoll = null;
    }
    if (previewActive) {
      previewActive = false;
      post('/api/motion/preview', { on: false });
    }
    // Nothing about the motion pane's last poll belongs on the main view:
    // leaving the boxes behind would show them frozen over the video.
    motionData = null;
    motionDbgKey = -1;
    el('zones').classList.add('hidden');
    el('zones').innerHTML = '';
    if (drawing) { drawing = null; updateDrawUi(); }
  }
  updatePan();
}
function openPane(which) {
  // The button of the pane that is open hides it; any other button switches.
  pane = pane === which ? 'hidden' : which;
  applyPane();
}
el('paneToggle').onclick = function() { openPane('settings'); };
el('recPaneToggle').onclick = function() { openPane('recording'); };
el('motionPaneToggle').onclick = function() { openPane('motion'); };
el('dbgToggle').onclick = function() {
  debugOpen = !debugOpen;
  this.textContent = debugOpen ? 'Hide debug' : 'Show debug';
  applyPane();
};
el('paneClose').onclick = el('recPaneClose').onclick = el('motionPaneClose').onclick = function() {
  pane = 'hidden';
  applyPane();
};
el('loginBtn').onclick = function() { el('loginForm').classList.toggle('hidden'); };
el('logoutBtn').onclick = function() { post('/api/logout', {}).then(function() { location.reload(); }); };
function doLogin() {
  var b = el('doLogin');
  if (b.disabled) { return; }
  b.disabled = true;
  b.textContent = 'Logging in...';
  el('loginErr').textContent = '';
  post('/api/login', { user: el('l_user').value, pass: el('l_pass').value }).then(function(r) {
    if (r.ok) { location.reload(); return; }
    b.disabled = false;
    b.textContent = 'Log in';
    el('loginErr').textContent = 'Wrong username or password';
  }).catch(function() {
    b.disabled = false;
    b.textContent = 'Log in';
    el('loginErr').textContent = 'Could not reach the phone';
  });
}
el('loginFormEl').addEventListener('submit', function(e) {
  e.preventDefault();
  doLogin();
});
// ---- the recording pane --------------------------------------------------
// The list is polled on its own timer, only while the pane is open (applyPane
// starts and stops it), because every poll lists the folder on the phone.
var recPoll = null;
var motionPoll = null;
var previewActive = false;
var recCount = 0;
var recListKey = '';
var motionDbgKey = -1;
var motionSince = 0;
var recPlaying = null;
// Pre-roll and average frame rate per recording, from /api/record/list, and
// the one playing now. The rate is the file's own - samples over seconds -
// so it shows what the encoder actually delivered, not what was configured.
var recPreRolls = {};
var recFps = {};
var recPreRoll = 0;
// Changes to the cap and the bitrate are still on their way to the phone
// while these hold, and the poll must not overwrite the fields meanwhile.
var capServer = 10;     // what the phone last said the cap was
var capWant = null;     // what the operator asked for, until the phone agrees
var capTries = 0;
var bitServer = 0;      // what the phone last said the bitrate was
var bitWant = null;     // what the operator asked for, until the phone agrees
var bitTries = 0;       // polls spent waiting for the phone to agree
var bitTimer = 0;       // debounce while the value is being spun or typed
var bitInFlight = false;
function bitPending() { return bitWant !== null || bitTimer !== 0 || bitInFlight; }
// Two answers to /api/record/list can arrive out of order: the one asked for
// before a click must not land after the one asked for by the click and put
// the old number back. Only the newest answer is allowed to write anything.
var recRefreshSeq = 0;
var recNoteSeen = null;
var recNoteArmed = false;
// Glyphs for the video rows: a record dot's worth of pixels each, and they
// read the same on every platform, unlike font-dependent symbols.
var ICON_PLAY = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M5 3.1 12.7 8 5 12.9z"/></svg>';
var ICON_STOP = '<svg viewBox="0 0 16 16" aria-hidden="true"><rect x="4" y="4" width="8" height="8" rx="1.2"/></svg>';
var ICON_BIN = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M6.2 1.6h3.6v1.1h3.6v1.5H2.6V2.7h3.6zM3.5 5.5h9l-.7 8.9H4.2z"/></svg>';
var ICON_DOWN = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M7.2 1.8h1.6v5l2.1-2.1 1.1 1.1L8 9.9 4 5.8l1.1-1.1 2.1 2.1z"/><path d="M2.8 11.2h10.4v1.5H2.8z"/></svg>';
var ICON_PREV = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M10.4 2.4 4.8 8l5.6 5.6 1.2-1.2L7.2 8l4.4-4.4z"/></svg>';
var ICON_NEXT = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M5.6 2.4 11.2 8l-5.6 5.6-1.2-1.2L8.8 8 4.4 3.6z"/></svg>';
var ICON_PAUSE = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M4.2 2.8h2.6v10.4H4.2zM9.2 2.8h2.6v10.4H9.2z"/></svg>';
var ICON_SOUND = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M8.4 2.2 4.8 5.2H2.4v5.6h2.4l3.6 3z"/><path d="M10.8 5.2a4 4 0 0 1 0 5.6l-1-1a2.6 2.6 0 0 0 0-3.6z"/></svg>';
var ICON_MUTED = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M8.4 2.2 4.8 5.2H2.4v5.6h2.4l3.6 3z"/><path d="m10.4 5.8 3.6 4.4M14 5.8l-3.6 4.4" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round"/></svg>';
var ICON_FULL = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M2.8 2.8h3.8v1.5H4.3v2.3H2.8zM9.4 2.8h3.8v3.8h-1.5V4.3H9.4zM2.8 9.4h1.5v2.3h2.3v1.5H2.8zM11.7 9.4h1.5v3.8H9.4v-1.5h2.3z"/></svg>';
// A camera, a crop's two corner strokes and a magnifier with a minus: the
// player's picture tools, all drawn as strokes so they read at 13 px.
var ICON_SNAP = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M2.2 4.9h3.1l1.2-2h3.2l1.2 2h3v8.4H2.2z" fill="none" stroke="currentColor" stroke-width="1.3"/><circle cx="8" cy="9.1" r="2.5" fill="none" stroke="currentColor" stroke-width="1.3"/></svg>';
var ICON_CROP = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M4.9 1.4v9.7h9.7M1.4 4.9h9.7v9.7" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round"/></svg>';
var ICON_ZOOMRESET = '<svg viewBox="0 0 16 16" aria-hidden="true"><circle cx="6.9" cy="6.9" r="4.5" fill="none" stroke="currentColor" stroke-width="1.3"/><path d="M10.3 10.3 14 14M4.6 6.9h4.6" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round"/></svg>';
// The motion pane's triangle, so the jump reads as "the motion thing".
var ICON_MOTION = '<svg viewBox="0 0 24 24" aria-hidden="true"><polygon points="8 5 16 5 20 19 4 19"/></svg>';
// The name carries what started the recording and when: "zone2-20261208-
// 154238.mp4". The digits are the phone's clock, so they are shown as they
// are, not shifted by the browser's timezone.
function recParseName(name) {
  var m = /^([a-z]+\d*)-(\d{8})-(\d{6})\.(mp4|jpg)$/.exec(name || '');
  if (!m) { return null; }
  return {
    who: m[1],
    when: new Date(+m[2].slice(0, 4), +m[2].slice(4, 6) - 1, +m[2].slice(6, 8),
      +m[3].slice(0, 2), +m[3].slice(2, 4), +m[3].slice(4, 6)),
  };
}
// What started it, in words: zones by number, sessions started by hand as
// manual. The zone number is the useful half; the file name still has it all.
function recWho(parsed) {
  if (!parsed) { return ''; }
  if (parsed.who === 'video') { return 'manual'; }
  return parsed.who.replace('zone', 'zone ');
}
function recFmtWhen(d) {
  var opts = { weekday: 'short', day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit', second: '2-digit' };
  if (d.getFullYear() !== new Date().getFullYear()) { opts.year = 'numeric'; }
  return d.toLocaleString(undefined, opts);
}
// The list rows get the compact form: no weekday, no "ago", so the pane
// stays narrow and the player keeps the roomy label.
function recFmtWhenShort(d) {
  var opts = { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit', second: '2-digit' };
  if (d.getFullYear() !== new Date().getFullYear()) { opts.year = 'numeric'; }
  return d.toLocaleString(undefined, opts);
}
var recRtf = null;
try { recRtf = new Intl.RelativeTimeFormat(undefined, { numeric: 'auto', style: 'long' }); } catch (e) {}
function recRelText(d) {
  var s = Math.round((Date.now() - d.getTime()) / 1000);
  if (s < 0) { s = 0; }
  if (s < 60) { return 'just now'; }
  if (!recRtf) { return ''; }
  if (s < 3600) { return recRtf.format(-Math.floor(s / 60), 'minute'); }
  if (s < 86400) { return recRtf.format(-Math.floor(s / 3600), 'hour'); }
  var days = Math.floor(s / 86400);
  if (days < 14) { return recRtf.format(-days, 'day'); }
  if (days < 63) { return recRtf.format(-Math.floor(days / 7), 'week'); }
  return recRtf.format(-Math.floor(days / 30.44), 'month');
}
function recFmtSize(b) {
  if (b == null || b === undefined || isNaN(b)) { return '-'; }
  if (b < 1024) { return b + ' B'; }
  if (b < 1024 * 1024) { return (b / 1024).toFixed(1) + ' KB'; }
  return (b / 1024 / 1024).toFixed(1) + ' MB';
}
// Whole megabytes with thousands separators, the way a person reads them.
function recMB(b) {
  if (b == null || b === undefined || isNaN(b)) { return '-'; }
  return group(Math.round(b / 1048576));
}
// One decimal place, still grouped: "1,234.5".
function recMB1(b) {
  if (b == null || b === undefined || isNaN(b)) { return '-'; }
  var s = (Math.round(b / 104857.6) / 10).toFixed(1);
  var p = s.split('.');
  return group(parseInt(p[0], 10)) + '.' + p[1];
}
function group(n) {
  return String(n).replace(/\B(?=(\d{3})+(?!\d))/g, ',');
}
function recFmtDur(s) {
  if (!s || s <= 0) { return ''; }
  s = Math.round(s);
  var m = Math.floor(s / 60);
  return (m ? m + ' min ' : '') + (s % 60) + ' s';
}
function recMsg(text) {
  var m = el('recMsg');
  m.textContent = text || '';
  m.classList.toggle('hidden', !text);
  if (text) {
    clearTimeout(recMsg.t);
    recMsg.t = setTimeout(function() { recMsg(''); }, 8000);
  }
}
function recStopPlayer() {
  var v = el('recPlay');
  try { v.pause(); } catch (e) {}
  if (document.fullscreenElement && document.exitFullscreen) { document.exitFullscreen().catch(function() {}); }
  v.removeAttribute('src');
  // The zoom belongs to this visit, not to the recording list.
  rpView = null;
  rpApplyZoom();
  rpSetCropping(false);
  el('recPlayerOverlay').classList.add('hidden');
  rpChrome(true);
  recPlaying = null;
  recPreRoll = 0;
  el('rpInfo').classList.add('hidden');
  updatePlayButtons();
}
// Keep each row's icon and highlight in step with what is playing in the
// modal. The rows are never rebuilt for this, so the list does not move.
function updatePlayButtons() {
  var b = el('recList').querySelectorAll('button[data-play]');
  for (var i = 0; i < b.length; i++) {
    var on = b[i].getAttribute('data-play') === recPlaying;
    b[i].innerHTML = on ? ICON_STOP : ICON_PLAY;
    b[i].title = on ? 'Stop' : 'Play';
    b[i].setAttribute('aria-label', b[i].title + ' ' + b[i].getAttribute('data-play'));
    var row = b[i].closest('.vrow');
    if (row) { row.classList.toggle('playing', on); }
  }
}

function recPlay(name) {
  recPlaying = name;
  recPreRoll = recPreRolls[name] || 0;
  updatePlayButtons();
  var parsed = recParseName(name);
  el('recPlayerName').textContent = parsed
    ? [recWho(parsed), recFmtWhen(parsed.when)].filter(Boolean).join(' · ')
    : name;
  el('recPlayerName').title = name;
  var rel = el('recPlayerRel');
  if (parsed) {
    rel.dataset.stamp = name;
    rel.textContent = recRelText(parsed.when);
    rel.classList.remove('hidden');
  } else {
    rel.classList.add('hidden');
  }
  var dl = el('recPlayerDl');
  dl.href = '/video/file/' + encodeURIComponent(name);
  dl.download = name;
  el('recPlayerOverlay').classList.remove('hidden');
  var v = el('recPlay');
  // The name is in the path so a browser's own download uses it; the query
  // form is still accepted for links made before this.
  v.src = '/video/file/' + encodeURIComponent(name);
  v.play().catch(function() {});
  rpUpdate();
  recStepButtons();
}

// ---- Next and previous in the player --------------------------------------
// The list is newest first, so "next" walks down it to older recordings and
// "previous" back up. The buttons only need the row names, which the list
// holds in order.
function recRowNames() {
  var rows = el('recList').querySelectorAll('.vrow');
  var out = [];
  for (var i = 0; i < rows.length; i++) { out.push(rows[i].dataset.name); }
  return out;
}
function recStepButtons() {
  var names = recRowNames();
  var i = recPlaying ? names.indexOf(recPlaying) : -1;
  // Next means forward in time: a newer recording, which sits higher in the
  // newest-first list. Prev walks back to older ones.
  el('recNext').disabled = i <= 0;
  el('recPrev').disabled = i < 0 || i >= names.length - 1;
}
function recStep(dir) {
  var names = recRowNames();
  if (!names.length) { return; }
  var i = recPlaying ? names.indexOf(recPlaying) : -1;
  if (i < 0) { return; }
  var j = i - dir;
  if (j < 0 || j >= names.length) { return; }
  recPlay(names[j]);
  recScrollToPlaying();
}

/**
 * The playing row keeps three rows of clear space above and below it in the
 * list, so the neighbours you are about to step into are already on screen.
 * A list shorter than that cannot manage it; the clamps keep it in range.
 */
function recScrollToPlaying() {
  var list = el('recList');
  var row = list.querySelector('.vrow.playing');
  if (!row) { return; }
  var margin = 3 * (row.offsetHeight + 14);   // row height plus its 7px top and bottom margins
  var posTop = row.getBoundingClientRect().top - list.getBoundingClientRect().top;
  var posBot = posTop + row.offsetHeight;
  var max = Math.max(0, list.scrollHeight - list.clientHeight);
  var want = null;
  if (posTop < margin) { want = list.scrollTop + posTop - margin; }
  else if (posBot > list.clientHeight - margin) { want = list.scrollTop + posBot - list.clientHeight + margin; }
  if (want == null) { return; }
  list.scrollTop = Math.max(0, Math.min(max, want));
}

// ---- The transport bar -----------------------------------------------------
// The video's own controls keep their clock at 0 = first pre-roll frame, but
// their seek slider does not span the video's width (Firefox runs it between
// the play button and the time readout), so a marker over the picture can
// never be lined up with it. This strip is the player's own ruler: 0% is the
// first frame, 100% the last, and the motion marker is a plain percentage of
// it, so strip, marker and the time readout cannot disagree.
function rpFmt(t) {
  if (!isFinite(t) || t < 0) { t = 0; }
  t = Math.floor(t);
  var s = t % 60, m = Math.floor(t / 60) % 60, h = Math.floor(t / 3600);
  var ss = (s < 10 ? '0' : '') + s, mm = (m < 10 ? '0' : '') + m;
  return h ? h + ':' + mm + ':' + ss : m + ':' + ss;
}
function rpUpdate() {
  var v = el('recPlay');
  var dur = v.duration || 0;
  var cur = dur ? v.currentTime : 0;
  el('rpFill').style.width = (dur ? (cur / dur * 100) : 0) + '%';
  el('rpTime').textContent = rpFmt(cur) + ' / ' + rpFmt(dur);
  el('rpPlay').innerHTML = v.paused ? ICON_PLAY : ICON_PAUSE;
  el('rpMute').innerHTML = v.muted ? ICON_MUTED : ICON_SOUND;
  var mark = el('rpMark');
  var on = recPreRoll > 0 && dur > recPreRoll + 0.25;
  el('recMotion').classList.toggle('hidden', !on);
  mark.classList.toggle('hidden', !on);
  if (on) { mark.style.left = (recPreRoll / dur * 100) + '%'; }
  // The video element knows the real size; the rate comes from the file's
  // own metadata, so a recording made at a rate the encoder could not
  // sustain shows the rate it actually has. Events queued by closing the
  // player still land here, so the closed state wins outright.
  var info = el('rpInfo'), bits = [];
  if (!el('recPlayerOverlay').classList.contains('hidden')) {
    if (v.videoWidth) { bits.push(v.videoWidth + '\u00d7' + v.videoHeight); }
    var fps = recPlaying ? recFps[recPlaying] : 0;
    if (fps) { bits.push(fps + ' fps'); }
  }
  info.textContent = bits.join(' \u00b7 ');
  info.classList.toggle('hidden', bits.length === 0);
}
function rpToggle() {
  var v = el('recPlay');
  // play() on a clip that ran to the end starts it again from the beginning.
  if (v.paused) { v.play().catch(function() {}); } else { v.pause(); }
}
var rpDragging = false;
function rpSeekTo(x) {
  var v = el('recPlay'), r = el('rpTrack').getBoundingClientRect();
  var frac = r.width ? (x - r.left) / r.width : 0;
  if (frac < 0) { frac = 0; }
  if (frac > 1) { frac = 1; }
  if (v.duration) { v.currentTime = frac * v.duration; rpUpdate(); }
}

/**
 * The wrap around the video is given the largest rectangle with the video's
 * own ratio that fits the space. The bars float over the picture and get out
 * of its way while it plays, so the space they would have stolen is picture.
 */
function rpFit() {
  var v = el('recPlay'), fit = el('recFit'), wrap = el('recVidWrap');
  var vw = v.videoWidth, vh = v.videoHeight;
  var aw = fit.clientWidth, ah = fit.clientHeight;
  if (!vw || !vh || !aw || !ah) { return; }
  var w = Math.min(aw, ah * vw / vh);
  wrap.style.width = Math.floor(w) + 'px';
  wrap.style.height = Math.floor(w * vh / vw) + 'px';
}

// The top bar and the transport fade out while a clip is playing and come
// back at the first movement of the mouse, or as soon as it is paused.
var rpIdleTimer = 0;
function rpChrome(show) {
  clearTimeout(rpIdleTimer);
  el('recPlayerOverlay').classList.toggle('rpidle', !show);
  if (show && !el('recPlay').paused) {
    rpIdleTimer = setTimeout(function() { rpChrome(false); }, 2500);
  }
}

// ---- Zooming into the picture ---------------------------------------------
// A view is a rectangle in the video's own 0-1 coordinates, so it survives a
// resize, a pane opening and full screen, which only change the picture's
// size on screen. Null is the whole frame. Zooming never distorts the
// picture: the box's longer side is made to fill it, so the shorter side
// shows a little more than was drawn.
var rpView = null;
var rpCropping = false;
var rpDrag = null;
var rpPan = null;
var rpSuppressClick = false;

function rpApplyZoom() {
  var v = el('recPlay');
  el('recPlayerOverlay').classList.toggle('zoomed', !!rpView);
  if (!rpView) {
    v.style.transform = '';
    el('rpZoomReset').classList.add('hidden');
    return;
  }
  var k = 1 / Math.max(rpView.w, rpView.h);
  var cx = rpView.x + rpView.w / 2, cy = rpView.y + rpView.h / 2;
  v.style.transformOrigin = '0 0';
  v.style.transform = 'translate(' + ((0.5 - k * cx) * 100) + '%,' +
    ((0.5 - k * cy) * 100) + '%) scale(' + k + ')';
  el('rpZoomReset').classList.remove('hidden');
}

// Dragging the picture moves it with the finger, so the view moves the other
// way. The limit is what is visible, not the drawn box: a box that is much
// wider than it is tall also shows some ground above and below itself, and
// that ground can be looked at. Either way no edge is dragged into view.
function rpPanBy(dx, dy) {
  if (!rpView) { return; }
  var v = el('recPlay');
  var w = v.clientWidth, h = v.clientHeight;
  if (!w || !h) { return; }
  var s = Math.max(rpView.w, rpView.h);
  var k = 1 / s;
  var cx = rpView.x + rpView.w / 2 - dx / (w * k);
  var cy = rpView.y + rpView.h / 2 - dy / (h * k);
  cx = Math.max(s / 2, Math.min(1 - s / 2, cx));
  cy = Math.max(s / 2, Math.min(1 - s / 2, cy));
  rpView.x = cx - rpView.w / 2;
  rpView.y = cy - rpView.h / 2;
  rpApplyZoom();
}

// The wheel zooms around the pointer: whatever is under it stays under it,
// so a detail can be enlarged without hunting for it again afterwards. It
// works from the whole frame in, so the wheel alone is enough with a mouse;
// the crop button is what a touch screen has instead.
var rpWheelTimer = 0;
function rpWheelFlash() {
  el('recPlayerOverlay').classList.add('zooming');
  clearTimeout(rpWheelTimer);
  rpWheelTimer = setTimeout(function() {
    el('recPlayerOverlay').classList.remove('zooming');
  }, 180);
}
function rpWheelZoom(e) {
  if (rpCropping) { return; }
  var r = el('recVidWrap').getBoundingClientRect();
  if (!r.width || !r.height) { return; }
  e.preventDefault();
  rpChrome(true);
  var cur = rpView || { x: 0, y: 0, w: 1, h: 1 };
  var s = Math.max(cur.w, cur.h);
  // Wheel up (a negative delta) is closer; one notch is about a sixth.
  var ns = Math.max(0.02, Math.min(1, s * Math.exp(e.deltaY * 0.0015)));
  if (ns >= 0.999) {
    if (rpView) {
      rpView = null;
      rpWheelFlash();
      rpApplyZoom();
    }
    return;
  }
  // The point under the pointer, as a fraction across the visible area.
  var u = (e.clientX - r.left) / r.width;
  var q = (e.clientY - r.top) / r.height;
  var cx = cur.x + cur.w / 2, cy = cur.y + cur.h / 2;
  var px = cx + (u - 0.5) * s, py = cy + (q - 0.5) * s;
  cx = px - (u - 0.5) * ns;
  cy = py - (q - 0.5) * ns;
  cx = Math.max(ns / 2, Math.min(1 - ns / 2, cx));
  cy = Math.max(ns / 2, Math.min(1 - ns / 2, cy));
  var ratio = ns / s;
  rpView = {
    x: cx - cur.w * ratio / 2,
    y: cy - cur.h * ratio / 2,
    w: cur.w * ratio,
    h: cur.h * ratio,
  };
  rpWheelFlash();
  rpApplyZoom();
}

// A box drawn on an already zoomed picture means that part of what is on
// screen, not of the whole frame, so it is composed with the view in force.
function rpZoomTo(r) {
  var cur = rpView || { x: 0, y: 0, w: 1, h: 1 };
  rpView = {
    x: cur.x + r.x * cur.w,
    y: cur.y + r.y * cur.h,
    w: r.w * cur.w,
    h: r.h * cur.h,
  };
  rpApplyZoom();
}

// Back to the whole frame in one press: the button exists to undo a zoom,
// and stepping out of a deep one a box at a time is a chore.
function rpZoomReset() {
  if (!rpView) { return; }
  rpView = null;
  rpApplyZoom();
  rpChrome(true);
}

function rpSetCropping(on) {
  rpCropping = !!on;
  el('recPlayerOverlay').classList.toggle('cropping', rpCropping);
  el('rpCrop').classList.toggle('on', rpCropping);
  el('rpCrop').title = rpCropping ? 'Drag a box on the picture' : 'Draw a box to zoom into';
  rpDrag = null;
  el('recCropBox').classList.add('hidden');
  rpChrome(true);
}function rpPoint(e) {
  var r = el('recVidWrap').getBoundingClientRect();
  return {
    x: r.width ? Math.max(0, Math.min(1, (e.clientX - r.left) / r.width)) : 0,
    y: r.height ? Math.max(0, Math.min(1, (e.clientY - r.top) / r.height)) : 0,
  };
}
function rpDrawBox() {
  if (!rpDrag) { return; }
  var b = el('recCropBox');
  b.style.left = (Math.min(rpDrag.x0, rpDrag.x1) * 100) + '%';
  b.style.top = (Math.min(rpDrag.y0, rpDrag.y1) * 100) + '%';
  b.style.width = (Math.abs(rpDrag.x1 - rpDrag.x0) * 100) + '%';
  b.style.height = (Math.abs(rpDrag.y1 - rpDrag.y0) * 100) + '%';
  b.classList.remove('hidden');
}
function rpEndCrop() {
  if (!rpDrag) { return; }
  var d = rpDrag;
  rpDrag = null;
  rpSetCropping(false);
  // A pointerup also produces a click; the picture must not pause because a
  // box was drawn over it. A drag that never becomes a click (a cancelled
  // pointer) must not swallow the next one either, so the flag expires.
  rpSuppressClick = true;
  setTimeout(function() { rpSuppressClick = false; }, 400);
  var x = Math.min(d.x0, d.x1), y = Math.min(d.y0, d.y1);
  var w = Math.abs(d.x1 - d.x0), h = Math.abs(d.y1 - d.y0);
  // A tap, or something too small to aim at, only leaves the mode.
  if (w < 0.03 || h < 0.03) { return; }
  rpZoomTo({ x: x, y: y, w: w, h: h });
  rpChrome(true);
}

function rpEndPan() {
  if (!rpPan) { return; }
  var moved = rpPan.moved;
  rpPan = null;
  el('recPlayerOverlay').classList.remove('panning');
  // A drag must not also be read as a click: that would pause the picture
  // every time it was dragged. A press that did not move keeps its meaning.
  if (!moved) { return; }
  rpSuppressClick = true;
  setTimeout(function() { rpSuppressClick = false; }, 400);
}

// ---- A picture of the frame -----------------------------------------------
function rpOffset(t) {
  t = Math.max(0, Math.floor(t || 0));
  var h = Math.floor(t / 3600), m = Math.floor(t / 60) % 60, s = t % 60;
  return (h ? h + 'h' : '') + m + 'm' + (s < 10 ? '0' : '') + s + 's';
}
function rpFrameName() {
  var base = (recPlaying || 'frame').replace(/\.mp4$/i, '');
  return base + '-at-' + rpOffset(el('recPlay').currentTime) + '.jpg';
}
// The frame as the player is showing it: the zoomed area only, taken from the
// file itself at its own resolution rather than from the scaled-down copy on
// screen. The canvas is filled in during the click, before the picture can
// move on to another frame.
function rpFrameCanvas() {
  var v = el('recPlay');
  var vw = v.videoWidth, vh = v.videoHeight;
  if (!vw || !vh) { return null; }
  var c = rpView || { x: 0, y: 0, w: 1, h: 1 };
  // What is on screen is the visible square around the box, not the box
  // itself: a wide box also shows some ground above and below. Saving the
  // square is what the player is actually showing.
  var s = Math.max(c.w, c.h);
  var x = Math.max(0, Math.min(1 - s, c.x + c.w / 2 - s / 2));
  var y = Math.max(0, Math.min(1 - s, c.y + c.h / 2 - s / 2));
  var sx = Math.round(x * vw), sy = Math.round(y * vh);
  var sw = Math.max(1, Math.round(s * vw)), sh = Math.max(1, Math.round(s * vh));
  var cv = document.createElement('canvas');
  cv.width = sw;
  cv.height = sh;
  cv.getContext('2d').drawImage(v, sx, sy, sw, sh, 0, 0, sw, sh);
  return cv;
}
var rpNoteTimer = 0;
function rpNote(text) {
  clearTimeout(rpNoteTimer);
  var n = el('rpNote');
  n.textContent = text || '';
  n.classList.toggle('hidden', !text);
  if (text) {
    rpNoteTimer = setTimeout(function() { n.classList.add('hidden'); }, 4000);
  }
}
function recRefresh() {
  if (!(window.S && window.S.admin)) { return; }
  if (el('recPane').classList.contains('hidden')) { return; }
  var seq = ++recRefreshSeq;
  fetch('/api/record/list').then(function(r) { return r.json(); }).then(function(d) {
    if (seq !== recRefreshSeq) { return; }
    recCount = (d.videos || []).length;
    el('deleteAllVids').disabled = !recCount;
    el('deleteAllVids').classList.toggle('hidden', !recCount);
    var btn = el('recBtn');
    btn.classList.toggle('danger', !!d.recording);
    if (!btn.disabled) {
      btn.textContent = d.recording ? 'Stop recording' : 'Record';
    }
    // Without a folder there is nowhere to write, and with streaming off the
    // phone is meant to be idle: both stop a session before it starts.
    var S = window.S || {};
    var canRecord = !!S.logFolder && !!S.streaming;
    btn.disabled = !canRecord && !d.recording;
    // The note is the last thing the recorder said. A page load must not
    // replay an old one, so the first answer only records what it saw; a
    // change after that is news.
    if (recNoteArmed) {
      if (d.note && d.note !== recNoteSeen) { recNoteSeen = d.note; recMsg(d.note); }
    } else {
      recNoteSeen = d.note;
      recNoteArmed = true;
    }
    // A field the operator is changing is not rewritten by the poll: the
    // phone's value is the stale one until the change has been sent and
    // answered, and rewriting mid-edit is what made the spinner jump. The
    // requested value stays on screen until a poll confirms the phone took
    // it, which also protects against an older answer arriving late.
    capServer = d.capPercent || 10;
    if (capWant !== null && capWant === capServer) {
      capWant = null;
      capTries = 0;
    } else if (capWant !== null && ++capTries > 6) {
      capWant = null;
      capTries = 0;
      if (document.activeElement !== el('s_cap')) { el('s_cap').value = capServer; }
      recMsg('The cap is still ' + capServer + ' percent');
    }
    if (capWant === null && document.activeElement !== el('s_cap')) {
      el('s_cap').value = capServer;
    }
    el('s_cap').disabled = !!d.recording;
    var mbps = d.bitrateMbps || 0;
    bitServer = mbps;
    if (bitWant !== null && Math.abs(mbps - bitWant) < 0.049) {
      // The phone has the value; from here the poll owns the field again.
      bitWant = null;
      bitTries = 0;
    } else if (bitWant !== null && ++bitTries > 6) {
      // The phone has had several polls and still disagrees: believe it
      // rather than leaving a number on screen that was not accepted.
      bitWant = null;
      bitTries = 0;
      if (document.activeElement !== el('s_bit')) { el('s_bit').value = mbps || 0; }
      recMsg('The bitrate is still ' + (mbps ? mbps + ' Mbit/s' : 'automatic'));
    }
    // The operator's value stays on screen until the phone confirms it, so
    // a poll can never drag the spinner back under their finger.
    if (bitWant === null && !bitPending() && document.activeElement !== el('s_bit')) {
      el('s_bit').value = mbps || 0;
    }
    el('s_bit').disabled = !!d.recording;
    el('recSpace').textContent = d.free == null
      ? 'Free - · cap - · used - (the space of this folder cannot be measured)'
      : 'Free ' + recMB(d.free) + ' MB · cap ' + recMB(d.cap) + ' MB · used ' +
        recMB1(d.used) + ' MB (' +
        (d.cap ? ((d.used || 0) / d.cap * 100).toFixed(1) : '0.0') + '%)';
    var vids = d.videos || [];
    recPreRolls = {};
    recFps = {};
    for (var r = 0; r < vids.length; r++) {
      if (vids[r].preRoll > 0) { recPreRolls[vids[r].name] = vids[r].preRoll; }
      if (vids[r].fps > 0) { recFps[vids[r].name] = vids[r].fps; }
    }
    // A rate that arrived after the player opened would otherwise wait for
    // the next timeupdate, and a paused player has none coming.
    if (recPlaying && !el('recPlayerOverlay').classList.contains('hidden')) { rpUpdate(); }
    var key = vids.map(function(v) { return v.name + ':' + v.size + ':' + (v.uploaded ? '1' : '0'); }).join('|');
    // The player lives in a modal now, so rebuilding never touches it. Only
    // rebuild when the list really changed, and keep the scroll position
    // anchored to the selected row so you do not lose your place.
    if (document.fullscreenElement || document.webkitFullscreenElement || key === recListKey) {
      updatePlayButtons();
      recStepButtons();
      return;
    }
    recListKey = key;
    var list = el('recList');
    var keepTop = list.scrollTop;
    var keepRel = null;
    var before = list.querySelectorAll('.vrow');
    for (var i = 0; i < before.length; i++) {
      if (before[i].dataset.name === recPlaying) {
        keepRel = before[i].getBoundingClientRect().top - list.getBoundingClientRect().top + list.scrollTop;
        break;
      }
    }
    list.innerHTML = '';
    if (!vids.length) {
      var p = document.createElement('p');
      p.className = 'hint';
      p.textContent = 'Nothing recorded yet.';
      list.appendChild(p);
      return;
    }
    // Newest first: the one just recorded is the one being looked for.
    var upOn = !!(S.upload && S.upload.enabled && S.upload.videos);
    var rows = [];
    vids.slice().reverse().forEach(function(v) {
      var row = document.createElement('div');
      row.className = 'vrow';
      row.dataset.name = v.name;
      var name = document.createElement('span');
      name.className = 'vname';
      name.title = v.name;
      var parsed = recParseName(v.name);
      name.textContent = parsed ? recFmtWhenShort(parsed.when) : v.name;
      var meta = document.createElement('span');
      meta.className = 'vmeta';
      // The size carries the upload state: a subdued red while it is still
      // waiting, green once it is on the server. Only while uploads are on,
      // because otherwise the colours would mean nothing.
      var head = [recWho(parsed), recFmtDur(v.seconds)].filter(Boolean).join(' · ');
      meta.textContent = head ? head + ' · ' : '';
      var size = document.createElement('span');
      size.className = 'vsize';
      size.textContent = recFmtSize(v.size);
      if (upOn) {
        size.classList.add(v.uploaded ? 'done' : 'wait');
        size.title = v.uploaded ? 'Uploaded to the server' : 'Waiting to upload';
      }
      meta.appendChild(size);
      var play = document.createElement('button');
      play.className = 'secondary';
      play.dataset.play = v.name;
      play.innerHTML = recPlaying === v.name ? ICON_STOP : ICON_PLAY;
      play.title = recPlaying === v.name ? 'Stop' : 'Play';
      play.setAttribute('aria-label', play.title + ' ' + v.name);
      play.onclick = function() {
        if (recPlaying === v.name) { recStopPlayer(); }
        else { recPlay(v.name); }
        recRefresh();
      };
      // Downloading is rare and lives in the player's bar; the rows keep
      // play and delete.
      var del = document.createElement('button');
      del.className = 'secondary';
      del.innerHTML = ICON_BIN;
      del.title = 'Delete';
      del.setAttribute('aria-label', 'Delete ' + v.name);
      del.onclick = function() {
        if (!confirm('Delete ' + v.name + '?')) { return; }
        del.disabled = true;
        post('/api/record/delete', { name: v.name }).then(function(r) {
          if (r.ok === false) {
            del.disabled = false;
            recMsg(r.error || 'Could not delete the video');
          } else {
            if (recPlaying === v.name) { recStopPlayer(); }
            recRefresh();
          }
        }).catch(function() { del.disabled = false; });
      };
      row.appendChild(name);
      row.appendChild(meta);
      row.appendChild(play);
      row.appendChild(del);
      rows.push(row);
    });
    rows.forEach(function(r) { list.appendChild(r); });
    list.scrollTop = keepTop;
    if (keepRel != null) {
      var after = list.querySelectorAll('.vrow');
      for (var j = 0; j < after.length; j++) {
        if (after[j].dataset.name === recPlaying) {
          list.scrollTop = after[j].getBoundingClientRect().top - list.getBoundingClientRect().top + list.scrollTop - keepRel;
          break;
        }
      }
    }
    updatePlayButtons();
    recStepButtons();
  }).catch(function() {});
}
function recPollTick() { recRefresh(); }
// The "(5 minutes ago)" bits age while the pane sits open; nothing else in
// the list does, so only they are rewritten, every half minute.
setInterval(function() {
  if (el('recPane').classList.contains('hidden')) { return; }
  var t = document.querySelectorAll('[data-stamp]');
  for (var i = 0; i < t.length; i++) {
    var parsed = recParseName(t[i].dataset.stamp);
    if (parsed) { t[i].textContent = recRelText(parsed.when); }
  }
}, 30000);
// ---- Motion activation ----------------------------------------------------
// Zones are polygons in normalized coordinates, so they work at any
// resolution with the aspect ratio they were drawn for. The list is polled
// once a second while the pane is open, which both refreshes the zone list
// and moves the live level fill on each slider.
var motionData = null;
var lastDetectorError = '';
var lastBatteryPause = false;
var lastZoneOnly = false;
var drawing = null;             // points of the zone being drawn
var zoneRowsBuiltFor = -1;

function motionMsg(text) {
  var m = el('motionMsg');
  m.textContent = text || '';
  m.classList.toggle('hidden', !text);
  if (text) {
    clearTimeout(motionMsg.t);
    motionMsg.t = setTimeout(function() { motionMsg(''); }, 8000);
  }
}

function motionTick() {
  if (!(window.S && window.S.admin)) { return; }
  if (el('motionPane').classList.contains('hidden')) { return; }
  // The poll also renews the phone's preview lease, which is what lets the
  // object boxes run with motion detection switched off.
  fetch('/api/motion/list?since=' + motionSince + '&preview=1').then(function(r) { return r.json(); }).then(function(d) {
    motionData = d;
    motionSince = d.now || motionSince;
    var b = el('motionBtn');
    b.disabled = !window.S.logFolder;
    b.textContent = d.enabled ? 'Stop motion' : 'Start motion';
    // Leave a slider alone while it is being dragged: the poll would pull the
    // handle, and the number above it, back to the old configured value.
    if (document.activeElement !== el('s_quiet')) { el('s_quiet').value = d.quiet || 30; }
    if (document.activeElement !== el('s_preroll')) { el('s_preroll').value = d.preRoll || 0; }
    var est = d.preRollEstimate || {};
    var hint = el('preRollHint');
    hint.textContent = est.message || '';
    hint.classList.toggle('err', !!est.tooHigh);
    if (document.activeElement !== el('s_level')) {
      el('s_level').value = d.level == null ? 85 : d.level;
      el('v_level').textContent = d.level == null ? 85 : d.level;
    }
    if (document.activeElement !== el('s_grid')) {
      el('s_grid').value = d.grid || 32;
      el('v_grid').textContent = d.grid || 32;
    }
    if (document.activeElement !== el('s_detector')) { el('s_detector').value = d.detector || 'grid'; }
    if (document.activeElement !== el('s_lightgate')) { el('s_lightgate').checked = d.lightGate !== false; }
    var cv = (d.detector || 'grid') === 'opencv';
    el('gridRow').classList.toggle('hidden', cv);
    el('lightRow').classList.toggle('hidden', !cv);
    var maxes = el('zoneList').querySelectorAll('.zhi');
    for (var i = 0; i < maxes.length; i++) { maxes[i].classList.toggle('hidden', !cv); }
    var derr = d.detectorError || '';
    if (derr !== lastDetectorError) { lastDetectorError = derr; if (derr) { motionMsg(derr); } }
    var bp = !!d.pausedBattery;
    if (bp !== lastBatteryPause) {
      lastBatteryPause = bp;
      if (bp) { motionMsg('Motion paused: battery below 10%. It restarts at 20%.'); }
    }
    var zo = !!d.zoneOnly;
    if (zo !== lastZoneOnly) {
      lastZoneOnly = zo;
      if (zo) { motionMsg('Battery low: detection limited to the zones to save power.'); }
    }
    drawZones();
    buildZoneList(d);
    renderMotionDebug(d.events || []);
  }).catch(function() {});
}

// Activation events from the phone: one line whenever the strongest zone's
// level rises by more than two points. Newest first.
function renderMotionDebug(events) {
  var box = el('motionDebug');
  var last = events.length ? events[events.length - 1].t : 0;
  if (last === motionDbgKey) { return; }
  motionDbgKey = last;
  if (!events.length) {
    box.innerHTML = '<p class="hint">No activations yet.</p>';
    return;
  }
  var out = '<table><thead><tr>' +
    '<th title="time of the tick">time</th>' +
    '<th title="overall level">all</th>' +
    '<th title="changed cells / cells compared">chg</th>' +
    '<th title="frame shift">shift</th>' +
    '<th title="peak pixel change">peak</th>' +
    '<th title="biggest level in any zone">big</th>' +
    '<th title="pixels rejected as lighting">light</th>' +
    '<th title="largest object in each zone">zones</th>' +
    '<th title="zones rejecting on size, with the size in slider units">reject</th>' +
    '<th title="zones meeting the recording size criteria">match</th>' +
    '<th title="zones that actually started a recording">trig</th>' +
    '</tr></thead><tbody>';
  for (var i = events.length - 1; i >= 0; i--) {
    var e = events[i];
    var d = new Date(e.t);
    var tm = [d.getHours(), d.getMinutes(), d.getSeconds()].map(function(n) {
      return (n < 10 ? '0' : '') + n;
    }).join(':') + '.' + ('00' + d.getMilliseconds()).slice(-3);
    out += '<tr>' +
      '<td class="hi">' + tm + '</td>' +
      '<td>' + e.overall + '%</td>' +
      '<td>' + e.changed + '/' + e.cells + '</td>' +
      '<td>' + e.shift + '</td>' +
      '<td>' + e.peak + '</td>' +
      '<td>' + e.biggest + '</td>' +
      '<td>' + (e.rejected || 0) + '</td>' +
      '<td>' + (e.zones || '') + '</td>' +
      '<td>' + (e.reject || '') + '</td>' +
      '<td>' + (e.match ? 'z' + e.match : '') + '</td>' +
      '<td>' + (e.trigger ? 'z' + e.trigger : '') + '</td>' +
      '</tr>';
  }
  box.innerHTML = out + '</tbody></table>';
}

function buildZoneList(d) {  var list = el('zoneList');
  var zones = d.zones || [];
  if (zones.length !== zoneRowsBuiltFor) {
    list.innerHTML = '';
    zoneRowsBuiltFor = zones.length;
    if (!zones.length) {
      var p = document.createElement('p');
      p.className = 'hint';
      p.textContent = 'No zones yet.';
      list.appendChild(p);
    }
    zones.forEach(function(z) {
      var row = document.createElement('div');
      row.className = 'zrow';
      // The number in a ring, so it reads as the same thing the overlay puts
      // on the video.
      var name = document.createElement('span');
      name.className = 'zid';
      name.textContent = z.id;
      name.title = 'Zone ' + z.id;
      var range = zoneRange(z);
      var del = document.createElement('button');
      del.className = 'secondary';
      del.innerHTML = ICON_BIN;
      del.title = 'Delete';
      del.setAttribute('aria-label', 'Delete zone ' + z.id);
      del.onclick = function() {
        if (!confirm('Delete zone ' + z.id + '?')) { return; }
        var left = ((motionData || {}).zones || [])
          .filter(function(x) { return x.id !== z.id; })
          .map(function(x) {
            return { sensitivity: x.sensitivity, max: x.max, points: x.points };
          });
        saveZones(left);
      };
      row.appendChild(name);
      row.appendChild(range);
      row.appendChild(del);
      list.appendChild(row);
    });
  }
  // The meters move without a rebuild, so a slider being dragged is not
  // pulled out from under the finger: the fill is the live level, the handle
  // is the sensitivity threshold, and red means the zone is firing.
  zones.forEach(function(z) {
    var r = list.querySelector('.zrange[data-id="' + z.id + '"]');
    if (!r) { return; }
    if (!r._dragging && !r._pending) { r._lo = z.sensitivity; r._hi = z.max == null ? 100 : z.max; }
    // The phone gives the highest level since the previous poll, so a spike
    // between polls still reaches us. Show it immediately, then settle back
    // to the live level quickly, keeping the meter lively.
    var live = z.level || 0;
    var shown = Math.max(live, z.peakSince || 0);
    paintRange(r, shown);
    clearTimeout(r._decay);
    if (shown > live) {
      r._decay = setTimeout(function() { paintRange(r, live); }, 700);
    }
  });
  el('zoneClear').classList.toggle('hidden', !zones.length || !!drawing);
}

// One control with two handles: the light handle is the minimum object size,
// the dark one the maximum. Pushing either handle past the other carries the
// other along, leaving a small gap so the range never collapses to zero.
var RANGE_GAP = 5;
var activeRange = null;

function zoneRange(z) {
  var r = document.createElement('div');
  r.className = 'zrange';
  r.dataset.id = z.id;
  r._lo = Math.max(1, z.sensitivity || 1);
  r._hi = z.max == null ? 100 : z.max;
  r._level = 0;
  r.innerHTML = '<div class="ztrack"></div><div class="zfill"></div>' +
    '<div class="zlevel"></div><div class="zlo zthumb"></div><div class="zhi zthumb"></div>';
  r.addEventListener('pointerdown', function(e) {
    if (e.button !== 0) { return; }
    var thumb = e.target.closest ? e.target.closest('.zthumb') : null;
    var which = thumb && thumb.classList.contains('zhi') ? 'hi' :
      (thumb && thumb.classList.contains('zlo') ? 'lo' : null);
    if (!which) {
      var v = rangePos(r, e);
      which = Math.abs(v - r._lo) <= Math.abs(v - r._hi) ? 'lo' : 'hi';
    }
    activeRange = { r: r, which: which };
    r._dragging = true;
    e.preventDefault();
  });
  paintRange(r, 0);
  return r;
}

function rangePos(r, e) {
  var b = r.getBoundingClientRect();
  return Math.max(0, Math.min(100, (e.clientX - b.left) / b.width * 100));
}

function paintRange(r, level) {
  r._level = level || 0;
  // 100 is not a real ceiling: levels stop at 100, so an upper bound of 100
  // means none at all. The dark handle is dimmed to say so.
  var unlimited = r._hi >= 100;
  var firing = r._level >= Math.max(1, r._lo) && (unlimited || r._level <= r._hi);
  var fill = r.querySelector('.zfill');
  fill.style.width = Math.max(r._level, 2) + '%';
  fill.style.background = firing ? '#e53935' : '#2b6cb0';
  var mark = r.querySelector('.zlevel');
  mark.style.left = r._level + '%';
  mark.style.display = r._level < 1 ? 'none' : '';
  var lo = r.querySelector('.zlo');
  lo.style.left = r._lo + '%';
  lo.dataset.val = String(Math.round(r._lo));
  var hi = r.querySelector('.zhi');
  hi.style.left = r._hi + '%';
  // A maximum of 100 is not a real ceiling: levels stop at 100, so the
  // handle shows an infinity sign rather than "100".
  hi.dataset.val = unlimited ? '\u221e' : String(Math.round(r._hi));
  hi.classList.toggle('unlimited', unlimited);
}

document.addEventListener('pointermove', function(e) {
  if (!activeRange) { return; }
  var r = activeRange.r;
  var v = rangePos(r, e);
  if (activeRange.which === 'lo') {
    if (v >= r._hi) {
      r._hi = Math.min(100, v + RANGE_GAP);
      r._lo = Math.max(1, Math.min(v, r._hi - RANGE_GAP));
    } else {
      r._lo = Math.max(1, Math.min(v, r._hi - RANGE_GAP));
    }
  } else if (r.querySelector('.zhi').classList.contains('hidden')) {
    // Grid mode has no upper bound: the dark handle stays at the end.
    r._hi = 100;
    r._lo = Math.max(1, Math.min(v, r._hi - RANGE_GAP));
  } else {
    if (v <= r._lo) {
      r._lo = Math.max(1, v - RANGE_GAP);
      r._hi = Math.max(v, r._lo + RANGE_GAP);
    } else {
      r._hi = Math.min(100, Math.max(v, r._lo + RANGE_GAP));
    }
  }
  paintRange(r, r._level);
});

document.addEventListener('pointerup', function() {
  if (!activeRange) { return; }
  activeRange.r._dragging = false;
  activeRange = null;
  saveZones();
});

// The zone set is sent in the compact form the phone stores:
// "aspect;sens:max:x,y,x,y,...;sens:...". The max is optional; old zone
// strings with no max are read as 100.
function zonesPayload(list) {
  var d = motionData || {};
  var parts = [(d.aspect || 1.7778).toFixed(4)];
  list.forEach(function(z) {
    parts.push(Math.max(1, z.sensitivity || 1) + ':' + (z.max == null ? 100 : z.max) + ':' + z.points.map(function(p) {
      return Number(p[0]).toFixed(4) + ',' + Number(p[1]).toFixed(4);
    }).join(','));
  });
  return parts.join(';');
}

// Dragging one handle and then the other can fire two saves within a few
// milliseconds. Coalesce them so an older write cannot land after a newer one.
var saveZonesTimer = null;
function saveZones(list) {
  clearTimeout(saveZonesTimer);
  // Keep the handles at the dragged positions until the phone acknowledges
  // the write; otherwise a poll in between snaps them back to the old values.
  var ranges = document.querySelectorAll('.zrange');
  for (var i = 0; i < ranges.length; i++) { ranges[i]._pending = true; }
  saveZonesTimer = setTimeout(function() { sendZones(list); }, 120);
}

function clearZonePending() {
  var ranges = document.querySelectorAll('.zrange');
  for (var i = 0; i < ranges.length; i++) { ranges[i]._pending = false; }
}

function sendZones(list) {
  var d = motionData || { zones: [] };
  // Without an explicit list (a slider change), the sensitivities come from
  // the sliders themselves: the polled copy here is whatever the phone last
  // sent, and writing that back would undo the drag.
  var payload = list || (d.zones || []).map(function(z) {
    var r = document.querySelector('.zrange[data-id="' + z.id + '"]');
    return {
      sensitivity: r ? Math.max(1, Math.round(r._lo)) : Math.max(1, z.sensitivity || 1),
      max: r ? Math.round(r._hi) : (z.max == null ? 100 : z.max),
      points: z.points,
    };
  });
  fetch('/api/motion/zones', {
    method: 'POST',
    headers: { 'Content-Type': 'text/plain' },
    body: zonesPayload(payload),
  }).then(function(r) { return r.json(); }).then(function(res) {
    clearZonePending();
    if (res.ok === false) { motionMsg(res.error || 'Could not save the zones'); }
    motionTick();
  }).catch(function() { clearZonePending(); motionMsg('No answer from the phone.'); });
}

function updateDrawUi() {
  var d = !!drawing;
  el('zoneAdd').classList.toggle('hidden', d);
  el('zoneClear').classList.toggle('hidden', d);
  el('zoneSave').classList.toggle('hidden', !d);
  el('zoneCancel').classList.toggle('hidden', !d);
  el('zoneSave').disabled = !drawing || drawing.length < 3;
  el('drawHint').classList.toggle('hidden', !d);
}

el('zoneAdd').onclick = function() {
  // A zone is drawn on live video: with streaming off there is nothing to
  // see, so switching it on here is the same as pressing its button.
  if (!(window.S && window.S.streaming)) { setSetting('streaming', 'true'); }
  drawing = [];
  updateDrawUi();
  drawZones();
};
el('zoneCancel').onclick = function() { drawing = null; updateDrawUi(); drawZones(); };
el('zoneClear').onclick = function() {
  var n = ((motionData || {}).zones || []).length;
  if (!n) { return; }
  if (!confirm('Delete all ' + n + ' zone' + (n === 1 ? '' : 's') + '?')) { return; }
  saveZones([]);
};
el('deleteAllVids').onclick = function() {
  var label = recCount ? recCount + ' saved video' + (recCount === 1 ? '' : 's') : 'all saved videos';
  if (!confirm('Delete ' + label + '? This cannot be undone.')) { return; }
  this.disabled = true;
  post('/api/record/delete-all', {}).then(function(r) {
    el('deleteAllVids').disabled = false;
    if (r.ok === false) { recMsg(r.error || 'Could not delete the videos'); }
    recRefresh();
  }).catch(function() { el('deleteAllVids').disabled = false; });
};
el('zoneSave').onclick = function() {
  if (!drawing || drawing.length < 3) { return; }
  var d = motionData || { zones: [] };
  var list = (d.zones || []).map(function(z) {
    return { sensitivity: z.sensitivity, points: z.points };
  });
  list.push({ sensitivity: 50, max: 100, points: drawing });
  drawing = null;
  updateDrawUi();
  saveZones(list);
};

el('motionBtn').onclick = function() {
  var b = el('motionBtn');
  if (b.disabled) { return; }
  b.disabled = true;
  post('/api/motion/set', { enabled: !((motionData || {}).enabled) }).then(function(r) {
    if (r.ok === false) { motionMsg(r.error || 'Could not change motion'); }
    b.disabled = !window.S.logFolder;
    motionTick();
  }).catch(function() { b.disabled = false; motionMsg('No answer from the phone.'); });
};

el('s_quiet').onchange = function() {
  var v = parseInt(this.value, 10) || 30;
  v = Math.max(5, Math.min(300, v));
  this.value = v;
  post('/api/motion/quiet', { seconds: v });
};
el('s_preroll').onchange = function() {
  var v = parseInt(this.value, 10) || 0;
  v = Math.max(0, Math.min(30, v));
  this.value = v;
  post('/api/motion/preroll', { seconds: v });
};
// The trigger level is the movement magnitude a cell must show before it
// counts: higher catches smaller and subtler movement, lower ignores it.
el('s_level').oninput = function() { el('v_level').textContent = this.value; };
el('s_level').onchange = function() {
  var v = parseInt(this.value, 10) || 85;
  v = Math.max(0, Math.min(100, v));
  this.value = v;
  el('v_level').textContent = v;
  post('/api/motion/level', { level: v });
};
// Grid size: the number of cells across the long edge. Smaller cells see
// finer detail (and more noise); the zone sliders scale with the grid.
el('s_grid').oninput = function() { el('v_grid').textContent = this.value; };
el('s_grid').onchange = function() {
  var v = parseInt(this.value, 10) || 32;
  v = Math.max(4, Math.min(160, v));
  this.value = v;
  el('v_grid').textContent = v;
  post('/api/motion/grid', { grid: v });
};

el('s_detector').onchange = function() {
  var self = this;
  self.disabled = true;
  post('/api/motion/detector', { detector: this.value }).then(function(r) {
    self.disabled = false;
    if (r.ok === false) { motionMsg(r.error || 'Could not change detector'); }
    motionTick();
  }).catch(function() { self.disabled = false; motionMsg('No answer from the phone.'); });
};
el('s_lightgate').onchange = function() {
  post('/api/motion/detector', {
    detector: el('s_detector').value, lightGate: this.checked,
  }).then(function(r) {
    if (r.ok === false) { motionMsg(r.error || 'Could not change the detector'); }
    motionTick();
  });
};

// The zone overlay is an SVG stretched over the picture itself, so drawing
// and panning share one coordinate space.
function placeZones() {
  var s = el('zones');
  var img = el('vid'), c = el('video');
  var r = img.getBoundingClientRect(), cr = c.getBoundingClientRect();
  if (!r.width || !r.height) { return false; }
  s.style.left = (r.left - cr.left) + 'px';
  s.style.top = (r.top - cr.top) + 'px';
  s.style.width = r.width + 'px';
  s.style.height = r.height + 'px';
  return true;
}

// The overlay belongs to the motion pane. The stream's load event fires for
// every frame in some browsers, and the window resize handler also calls in,
// so a draw after the pane has closed would put stale zones back over the
// main view - and every status poll closing the pane again would make them
// blink. Every path through drawZones therefore has to check the pane.
function motionPaneOpen() {
  return !!(window.S && window.S.admin) && pane === 'motion';
}

// Opening the pane changes the video's layout, so the first measurement is
// often the old size. Keep the SVG hidden until two consecutive frames have
// placed it at the settled size instead of showing a flash of wrong zones.
function revealOverlay() {
  var s = el('zones');
  if (!s.classList.contains('hidden')) { placeZones(); return; }
  var tries = 0;
  function step() {
    if (!motionPaneOpen()) { return; }
    if (!placeZones()) {
      if (++tries < 20) { requestAnimationFrame(step); }
      return;
    }
    requestAnimationFrame(function() {
      if (!motionPaneOpen()) { return; }
      placeZones();
      s.classList.remove('hidden');
    });
  }
  requestAnimationFrame(step);
}

function centroidOf(points) {
  var x = 0, y = 0;
  points.forEach(function(p) { x += p[0]; y += p[1]; });
  return [x / points.length, y / points.length];
}

function drawZones() {
  var s = el('zones');
  if (!motionPaneOpen()) {
    if (!s.classList.contains('hidden')) { s.classList.add('hidden'); }
    if (s.firstChild) { s.innerHTML = ''; }
    return;
  }
  var zones = (motionData || {}).zones || [];
  var boxes = (motionData || {}).boxes || [];
  if (!zones.length && !boxes.length && !drawing) {
    s.classList.add('hidden');
    s.innerHTML = '';
    return;
  }
  placeZones();
  var out = [];
  zones.forEach(function(z) {
    var pts = z.points.map(function(p) {
      return (p[0] * 1000).toFixed(1) + ',' + (p[1] * 1000).toFixed(1);
    }).join(' ');
    var firing = z.level >= z.sensitivity && z.level <= (z.max == null ? 100 : z.max);
    out.push('<polygon points="' + pts + '" fill="rgba(255,82,82,' +
      (firing ? 0.35 : 0.12) + ')" stroke="' + (firing ? '#ff1744' : '#ff8a80') +
      '" stroke-width="3"/>');
    var c = centroidOf(z.points);
    out.push('<text x="' + (c[0] * 1000).toFixed(0) + '" y="' + (c[1] * 1000).toFixed(0) +
      '" fill="#fff" font-size="60" text-anchor="middle" dominant-baseline="middle">' +
      z.id + '</text>');
  });
  // Detected objects over the whole picture: cyan normally, solid red only
  // when the object is between a zone's minimum and maximum size, i.e. when
  // it would start a recording. Being inside a zone is not red by itself.
  // These are drawn even with motion detection switched off.
  boxes.forEach(function(b) {
    var x = (b.x * 1000).toFixed(1), y = (b.y * 1000).toFixed(1);
    var w = (b.w * 1000).toFixed(1), h = (b.h * 1000).toFixed(1);
    var color = b.firing ? '#ff1744' : '#29b6f6';
    var width = b.firing ? 5 : 3;
    out.push('<rect x="' + x + '" y="' + y + '" width="' + w + '" height="' + h +
      '" fill="none" stroke="' + color + '" stroke-width="' + width + '"' +
      (b.firing ? '' : ' stroke-dasharray="14 8"') + '/>');
    out.push('<rect x="' + x + '" y="' + (Math.max(0, b.y * 1000 - 46)).toFixed(1) +
      '" width="44" height="42" rx="8" fill="' + color + '"/>');
    out.push('<text x="' + (Number(x) + 22).toFixed(1) + '" y="' +
      (Math.max(0, b.y * 1000 - 46) + 30).toFixed(1) +
      '" fill="#fff" font-size="38" text-anchor="middle">' + b.id + '</text>');
  });
  if (drawing && drawing.length) {
    out.push('<polyline points="' + drawing.map(function(p) {
      return (p[0] * 1000).toFixed(1) + ',' + (p[1] * 1000).toFixed(1);
    }).join(' ') + '" fill="none" stroke="#7cc4ff" stroke-width="3"/>');
    drawing.forEach(function(p) {
      out.push('<circle cx="' + (p[0] * 1000).toFixed(1) + '" cy="' + (p[1] * 1000).toFixed(1) +
        '" r="8" fill="#7cc4ff"/>');
    });
  }
  s.innerHTML = out.join('');
  revealOverlay();
}

// A click inside the picture adds a point while a zone is being drawn; the
// pan gesture stands down for the duration.
el('video').addEventListener('pointerdown', function(e) {
  if (!drawing) { return; }
  var r = el('vid').getBoundingClientRect();
  if (!r.width) { return; }
  drawing.push([
    Math.round(Math.max(0, Math.min(1, (e.clientX - r.left) / r.width)) * 10000) / 10000,
    Math.round(Math.max(0, Math.min(1, (e.clientY - r.top) / r.height)) * 10000) / 10000,
  ]);
  updateDrawUi();
  drawZones();
  e.preventDefault();
});

// Why a browser may refuse to download, and the one-time way out.
el('dlHelp').onclick = function(e) {
  e.preventDefault();
  el('dlHelpBox').classList.remove('hidden');
};
el('dlHelpClose').onclick = function() { el('dlHelpBox').classList.add('hidden'); };
el('dlHelpBox').onclick = function(e) { if (e.target === this) { this.classList.add('hidden'); } };
el('recPlayerClose').onclick = function() { recStopPlayer(); };
el('recPrev').innerHTML = ICON_PREV;
el('recNext').innerHTML = ICON_NEXT;
el('recMotion').innerHTML = ICON_MOTION;
el('recPlayerDl').innerHTML = ICON_DOWN;
el('recPrev').onclick = function() { recStep(-1); };
el('recNext').onclick = function() { recStep(1); };
el('recMotion').onclick = function() {
  var v = el('recPlay');
  try { v.currentTime = recPreRoll; } catch (e) {}
  v.play().catch(function() {});
};
el('rpPlay').innerHTML = ICON_PLAY;
el('rpMute').innerHTML = ICON_SOUND;
el('rpFull').innerHTML = ICON_FULL;
el('rpSnap').innerHTML = ICON_SNAP;
el('rpCrop').innerHTML = ICON_CROP;
el('rpZoomReset').innerHTML = ICON_ZOOMRESET;
el('rpPlay').onclick = rpToggle;
el('rpCrop').onclick = function() { rpSetCropping(!rpCropping); };
el('rpZoomReset').onclick = rpZoomReset;
// A click on the picture pauses or plays, the way every other player does.
// The wrap hugs the picture, so its clicks are all picture clicks; the
// strip's own clicks stop before here, so seeking never toggles by accident.
// While a box is being drawn the click that ends the drag is not a pause.
el('recVidWrap').addEventListener('click', function() {
  if (rpSuppressClick) { rpSuppressClick = false; return; }
  if (rpCropping) { return; }
  rpToggle();
});
el('recVidWrap').addEventListener('pointerdown', function(e) {
  if (rpCropping) {
    e.preventDefault();
    var p = rpPoint(e);
    rpDrag = { x0: p.x, y0: p.y, x1: p.x, y1: p.y };
    try { el('recVidWrap').setPointerCapture(e.pointerId); } catch (err) {}
    rpDrawBox();
    rpChrome(true);
    return;
  }
  // A zoomed picture can be dragged around. Nothing is prevented here, so a
  // press that does not move still arrives as a click and plays or pauses.
  if (!rpView) { return; }
  rpPan = { x: e.clientX, y: e.clientY, moved: false };
  try { el('recVidWrap').setPointerCapture(e.pointerId); } catch (err) {}
  el('recPlayerOverlay').classList.add('panning');
  rpChrome(true);
});
el('recVidWrap').addEventListener('pointermove', function(e) {
  if (rpDrag) {
    var p = rpPoint(e);
    rpDrag.x1 = p.x;
    rpDrag.y1 = p.y;
    rpDrawBox();
    return;
  }
  if (!rpPan) { return; }
  var dx = e.clientX - rpPan.x, dy = e.clientY - rpPan.y;
  // A few pixels of tremor are still a click, not a drag.
  if (!rpPan.moved && Math.abs(dx) + Math.abs(dy) < 4) { return; }
  rpPan.moved = true;
  rpPan.x = e.clientX;
  rpPan.y = e.clientY;
  rpPanBy(dx, dy);
});
el('recVidWrap').addEventListener('pointerup', function() { rpEndCrop(); rpEndPan(); });
el('recVidWrap').addEventListener('pointercancel', function() { rpEndCrop(); rpEndPan(); });
el('recVidWrap').addEventListener('wheel', rpWheelZoom, { passive: false });
// The snapshot saves what the player is showing: the zoomed part of the
// current frame, at the file's own resolution rather than the size of the
// window. The canvas is filled in now, while the click still counts as a
// gesture and the picture is still on the frame the user chose.
el('rpSnap').onclick = function() {
  var btn = el('rpSnap');
  if (btn.disabled) { return; }
  var cv = rpFrameCanvas();
  if (!cv) { rpNote('The picture has not started yet.'); return; }
  var name = rpFrameName();
  var save = null;
  if (window.showSaveFilePicker) {
    try {
      save = window.showSaveFilePicker({
        suggestedName: name,
        types: [{ description: 'JPEG image', accept: { 'image/jpeg': ['.jpg', '.jpeg'] } }]
      });
    } catch (e) { save = null; }
  }
  btn.disabled = true;
  var done = function() { btn.disabled = false; };
  var wrote = function() { rpNote('Saved ' + name); done(); };
  var write = function(blob) {
    if (!blob) { rpNote('The picture could not be encoded.'); done(); return; }
    if (!save) { downloadBlob(blob, name); wrote(); return; }
    save.then(function(h) {
      return h.createWritable().then(function(w) {
        return w.write(blob).then(function() { return w.close(); });
      });
    }).then(wrote).catch(function(e) {
      // Cancelling the dialog is not a failure, and no picture was saved.
      if (e && (e.name === 'AbortError' || e.name === 'NotAllowedError')) { done(); return; }
      downloadBlob(blob, name);
      wrote();
    });
  };
  cv.toBlob(write, 'image/jpeg', 0.95);
};
el('rpMute').onclick = function() { el('recPlay').muted = !el('recPlay').muted; };
el('rpFull').onclick = function() {
  if (document.fullscreenElement) { document.exitFullscreen().catch(function() {}); }
  else if (el('recPlayerOverlay').requestFullscreen) { el('recPlayerOverlay').requestFullscreen().catch(function() {}); }
};
el('rpTrack').addEventListener('pointerdown', function(e) {
  rpDragging = true;
  try { el('rpTrack').setPointerCapture(e.pointerId); } catch (err) {}
  rpSeekTo(e.clientX);
});
el('rpTrack').addEventListener('pointermove', function(e) { if (rpDragging) { rpSeekTo(e.clientX); } });
el('rpTrack').addEventListener('pointerup', function() { rpDragging = false; });
el('rpTrack').addEventListener('pointercancel', function() { rpDragging = false; });
// Everything the strip shows rides on the video's own events, so the fill,
// the readout and the icons cannot drift from what is playing.
['timeupdate', 'durationchange', 'loadedmetadata', 'play', 'pause',
 'volumechange', 'seeked', 'ended'].forEach(function(ev) {
  el('recPlay').addEventListener(ev, rpUpdate);
});
// The picture's box follows the metadata and the size of the space around it
// (a pane opening or closing, a window resize, full screen).
el('recPlay').addEventListener('loadedmetadata', rpFit);
if (window.ResizeObserver) {
  new ResizeObserver(function() { rpFit(); }).observe(el('recFit'));
} else {
  window.addEventListener('resize', rpFit);
}
window.addEventListener('fullscreenchange', rpFit);
el('recPlayerOverlay').addEventListener('pointermove', function() { rpChrome(true); });
el('recPlay').addEventListener('pause', function() { rpChrome(true); });
// A clip that has finished stays the current one: next and previous keep
// walking from where you are, and the row stays highlighted.
el('recPlay').addEventListener('error', function() { recPlaying = null; });
// Clicking anywhere outside the picture leaves the player: the dim ring
// around it and the black beside it are all "outside", and only the picture,
// the bars' buttons and the strip keep playing. The bars are exempt because
// their buttons would close the player the moment their own handler ran.
el('recPlayerOverlay').addEventListener('click', function(e) {
  if (e.target.closest('#recVidWrap') || e.target.closest('.rpbar') || e.target.closest('.rptransport')) { return; }
  // While a box is being chosen, a click outside the picture is how it is
  // abandoned - closing the player as well would be two steps at once.
  if (rpCropping) { rpSetCropping(false); return; }
  recStopPlayer();
});
document.addEventListener('keydown', function(e) {
  if (el('recPlayerOverlay').classList.contains('hidden')) { return; }
  // Escape in full screen is the browser's way out; only leave the player
  // when the second press arrives on a normal page. A box being drawn is
  // abandoned first, so one press does not throw the player away too.
  if (e.key === 'Escape' && !document.fullscreenElement) {
    if (rpCropping) { rpSetCropping(false); return; }
    recStopPlayer();
  }
  else if (e.key === ' ') { e.preventDefault(); rpToggle(); }
  else if (e.key === 'ArrowLeft') { el('recPlay').currentTime = Math.max(0, el('recPlay').currentTime - 5); }
  else if (e.key === 'ArrowRight') {
    var d = el('recPlay').duration || 0;
    el('recPlay').currentTime = Math.min(d, el('recPlay').currentTime + 5);
  }
});
// The trust commands are written with the address this page is actually on,
// so they work as pasted. The certificate itself is fetched with the page's
// own credentials and saved from a blob, which needs no second TLS
// handshake - that second handshake is exactly what Chrome refuses.
(function() {
  var url = location.protocol + '//' + location.host + '/cert';
  el('wCmd').textContent = 'curl -k -o andwebcam.crt ' + url + ' && certutil -addstore -user Root andwebcam.crt';
  el('mCmd').textContent = 'curl -k -o andwebcam.crt ' + url + ' && security add-trusted-cert -r trustRoot andwebcam.crt';
  el('lCmd').textContent = 'curl -k ' + url + ' | certutil -d sql:${'$'}HOME/.pki/nssdb -A -t "C,," -n andwebcam';
})();
el('dlCertBtn').onclick = function() {
  fetch('/cert').then(function(r) { return r.blob(); }).then(function(b) {
    var a = document.createElement('a');
    a.href = URL.createObjectURL(b);
    a.download = 'andwebcam.crt';
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(function() { URL.revokeObjectURL(a.href); }, 10000);
  }).catch(function() {
    window.location.href = '/cert';
  });
};
el('recBtn').onclick = function() {
  var b = el('recBtn');
  if (b.disabled) { return; }
  b.disabled = true;
  if (window.S && window.S.recording) {
    b.textContent = 'Stopping...';
    post('/api/record/stop', {}).then(function() {
      b.disabled = false;
      // The answer arrives before the file is finalized on the phone; check
      // again once it has been.
      setTimeout(recRefresh, 500);
      setTimeout(recRefresh, 2500);
    }).catch(function() { b.disabled = false; });
  } else {
    b.textContent = 'Starting...';
    post('/api/record/start', {}).then(function(r) {
      b.disabled = false;
      if (r.ok === false) {
        recMsg(r.error || 'Could not start recording');
        b.textContent = 'Record';
      }
      setTimeout(recRefresh, 500);
    }).catch(function() {
      b.disabled = false;
      b.textContent = 'Record';
    });
  }
};
el('s_cap').addEventListener('input', function() {
  var p = parseInt(this.value, 10);
  if (!isNaN(p) && p >= 1 && p <= 100) { capWant = p; capTries = 0; }
});
el('s_cap').onchange = function() {
  var p = parseInt(this.value, 10);
  if (isNaN(p) || p < 1 || p > 100) {
    capWant = null;
    this.value = capServer;
    recMsg('The cap is between 1 and 100 percent');
    return;
  }
  capWant = p;
  capTries = 0;
  post('/api/record/cap', { percent: p }).then(function(r) {
    if (r.ok === false) {
      if (capWant === p) { capWant = null; el('s_cap').value = capServer; }
      recMsg(r.error || 'Could not set the cap');
    }
    recRefresh();
  }).catch(function() {
    if (capWant === p) { capWant = null; el('s_cap').value = capServer; }
    recMsg('Could not reach the camera to set the cap');
  });
};
// The bitrate is sent as the spinner is used, half a second after the last
// movement, so a burst of clicks becomes one request carrying the value the
// operator stopped on. The field keeps that value until the phone confirms
// it; only then does the poll get to write the field again.
function recBitSend(m) {
  clearTimeout(bitTimer);
  bitTimer = 0;
  bitWant = m;
  bitTries = 0;
  bitInFlight = true;
  post('/api/record/bitrate', { mbps: m }).then(function(r) {
    bitInFlight = false;
    if (r.ok === false) {
      if (bitWant === m) {
        bitWant = null;
        el('s_bit').value = bitServer || 0;
      }
      recMsg(r.error || 'Could not set the bitrate');
    }
    recRefresh();
  }).catch(function() {
    bitInFlight = false;
    if (bitWant === m) {
      bitWant = null;
      el('s_bit').value = bitServer || 0;
    }
    recMsg('Could not reach the camera to set the bitrate');
  });
}
el('s_bit').addEventListener('input', function() {
  var m = parseFloat(this.value);
  if (isNaN(m) || m < 0 || m > 100 || (m > 0 && m < 0.1)) { return; }
  // Claim the field at once: even a poll that is already in flight must not
  // put the previous value back while the send waits out the debounce.
  bitWant = m;
  bitTries = 0;
  clearTimeout(bitTimer);
  bitTimer = setTimeout(function() { recBitSend(m); }, 500);
});
el('s_bit').onchange = function() {
  var m = parseFloat(this.value);
  if (isNaN(m) || m < 0 || m > 100 || (m > 0 && m < 0.1)) {
    clearTimeout(bitTimer);
    bitTimer = 0;
    bitWant = null;
    this.value = bitServer || 0;
    recMsg('The bitrate is 0 (automatic) or 0.1 to 100 Mbit/s');
    return;
  }
  recBitSend(m);
};
scaleMode = scalePref() || 'fit';
applyScale();
refresh();
setInterval(refresh, 2000);
</script>
</body>
</html>
"""

    /** The view at "/": just the picture and a hideaway control bar. */
    val PUBLIC_PAGE: String = """
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<title>andWebCam</title>
<style>
 :root { color-scheme: dark }
 html, body { margin:0; height:100%; background:#000; color:#ddd; overflow:hidden; font-family:system-ui,-apple-system,sans-serif }
 #video { position:fixed; inset:0; display:flex; align-items:center; justify-content:center; overflow:hidden; background:#000; touch-action:none }
 #vid, #freeze { display:block; width:100%; height:auto; max-height:100vh; object-fit:contain; user-select:none; -webkit-user-drag:none }
 #video.fitw #vid, #video.fitw #freeze { max-height:none }
 #video.fith #vid, #video.fith #freeze { width:auto; height:100vh; max-width:none }
 #video.oneone #vid, #video.oneone #freeze { width:auto; height:auto; max-width:none; max-height:none }
 #freeze { display:none }
 #msg { position:absolute; inset:0; z-index:2; display:none; align-items:center; justify-content:center; background:#000; color:#bbb; font-size:16px; text-align:center; padding:20px }
 #bar { position:absolute; left:0; right:0; bottom:0; z-index:3; display:flex; align-items:center; justify-content:center; gap:10px; padding:26px 12px 14px; background:linear-gradient(to top,rgba(0,0,0,.8),rgba(0,0,0,0)); opacity:0; transition:opacity .25s; pointer-events:none }
 #bar.show { opacity:1; pointer-events:auto }
 #bar button { background:rgba(20,20,20,.85); color:#ddd; border:1px solid #444; border-radius:6px; padding:7px 10px; font-size:12px; cursor:pointer }
 #bar button:hover { background:#333 }
 #bar button.on { background:#2b6cb0; border-color:#2b6cb0; color:#fff }
 #bar svg { width:15px; height:15px; display:block; fill:currentColor }
 #snap svg { fill:none; stroke:currentColor; stroke-width:1.8; stroke-linecap:round; stroke-linejoin:round }
 .seg { display:flex }
 .seg button { border-radius:0; border-left:0 }
 .seg button:first-child { border-radius:6px 0 0 6px; border-left:1px solid #444 }
 .seg button:last-child { border-radius:0 6px 6px 0 }
</style>
</head>
<body>
<div id="video">
  <img id="vid" alt="">
  <canvas id="freeze"></canvas>
  <div id="msg"></div>
  <div id="bar">
    <button id="pause" title="Pause or resume the stream" aria-label="Pause or resume"></button>
    <button id="sound" title="Listen to the camera" aria-label="Listen" style="display:none"><svg viewBox="0 0 24 24"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" fill="currentColor" stroke="none"/><path d="M15.5 8.5a5 5 0 0 1 0 7"/><path d="M18.5 5.5a9 9 0 0 1 0 13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg></button>
    <button id="snap" title="Save a snapshot" aria-label="Save a snapshot"><svg viewBox="0 0 24 24"><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/><circle cx="12" cy="13" r="4"/></svg></button>
    <span class="seg" id="scales">
      <button data-scale="fit" title="Fit the whole frame">Fit</button>
      <button data-scale="w" title="Fit width">W</button>
      <button data-scale="h" title="Fit height">H</button>
      <button data-scale="1" title="Actual size">1:1</button>
    </span>
  </div>
</div>
<script>
(function() {
  var box = document.getElementById('video');
  var img = document.getElementById('vid');
  var freeze = document.getElementById('freeze');
  var msg = document.getElementById('msg');
  var bar = document.getElementById('bar');
  var pauseBtn = document.getElementById('pause');
  var PLAY = '<svg viewBox="0 0 16 16"><path d="M5 3 13 8 5 13z"/></svg>';
  var PAUSE = '<svg viewBox="0 0 16 16"><path d="M4 3h3v10H4zm5 0h3v10H9z"/></svg>';
  var paused = false;
  var want = false;
  var streamToken = Math.random().toString(36).slice(2) + Date.now().toString(36);
  var hideTimer = null;
  var scaleMode = 'fit';
  try { scaleMode = localStorage.getItem('awcPubScale') || 'fit'; } catch (e) {}

  function message(t) {
    if (t) { msg.textContent = t; msg.style.display = 'flex'; }
    else { msg.style.display = 'none'; }
  }
  function icon() {
    pauseBtn.innerHTML = paused ? PLAY : PAUSE;
    pauseBtn.title = paused ? 'Resume' : 'Pause';
  }
  function start() {
    if (!want || paused) { return; }
    message('');
    freeze.style.display = 'none';
    img.style.display = '';
    img.src = '/video?src=' + streamToken + '&t=' + Date.now();
  }
  function stop(text) {
    freeze.style.display = 'none';
    img.removeAttribute('src');
    img.style.display = 'none';
    audioStop();
    message(text);
  }
  function applyScale() {
    box.classList.remove('fitw', 'fith', 'oneone');
    if (scaleMode === 'w') { box.classList.add('fitw'); }
    if (scaleMode === 'h') { box.classList.add('fith'); }
    if (scaleMode === '1') { box.classList.add('oneone'); }
    var b = box.querySelectorAll('#scales button');
    for (var i = 0; i < b.length; i++) { b[i].classList.toggle('on', b[i].getAttribute('data-scale') === scaleMode); }
  }
  function showBar() {
    bar.classList.add('show');
    clearTimeout(hideTimer);
    hideTimer = setTimeout(function() { bar.classList.remove('show'); }, 3000);
  }
  box.addEventListener('mousemove', showBar);
  box.addEventListener('pointerdown', showBar);
  box.addEventListener('touchstart', showBar, { passive: true });
  document.addEventListener('keydown', function(e) {
    if (e.key === ' ' && want) { e.preventDefault(); pauseBtn.click(); showBar(); }
  });
  pauseBtn.onclick = function() {
    paused = !paused;
    icon();
    if (paused) {
      audioStop();
      // Multipart JPEG has no pause: keep the frame that is on screen. The
      // stream is same-origin, so it can be copied into a canvas safely.
      if (img.naturalWidth > 0) {
        try {
          freeze.width = img.naturalWidth;
          freeze.height = img.naturalHeight;
          freeze.getContext('2d').drawImage(img, 0, 0);
          freeze.style.display = 'block';
        } catch (e) { freeze.style.display = 'none'; }
      }
      img.removeAttribute('src');
      img.style.display = 'none';
      message('');
    } else {
      start();
    }
    showBar();
  };
  document.getElementById('snap').onclick = function() { window.location = '/snapshot'; };
  var sb = box.querySelectorAll('#scales button');
  for (var j = 0; j < sb.length; j++) {
    sb[j].onclick = function() {
      scaleMode = this.getAttribute('data-scale');
      try { localStorage.setItem('awcPubScale', scaleMode); } catch (e) {}
      applyScale();
      showBar();
    };
  }
  img.onerror = function() { if (want && !paused) { setTimeout(start, 1000); } };

  // Live sound: raw 16 kHz mono PCM queued into an AudioContext. It starts
  // only on the button, because browsers block sound without a gesture.
  var soundBtn = document.getElementById('sound');
  var audioOn = false, audioCtx = null, audioNext = 0, audioAbort = null;
  var audioCarry = new Uint8Array(0);
  var audioToken = Math.random().toString(36).slice(2) + Date.now().toString(36);

  function soundIcon() {
    soundBtn.classList.toggle('on', audioOn);
    soundBtn.title = audioOn ? 'Mute the camera' : 'Listen to the camera';
  }
  function audioQueue(pcm) {
    if (!audioCtx || !pcm.length) { return; }
    var buf = audioCtx.createBuffer(1, pcm.length, 16000);
    var ch = buf.getChannelData(0);
    for (var i = 0; i < pcm.length; i++) { ch[i] = pcm[i] / 32768; }
    var src = audioCtx.createBufferSource();
    src.buffer = buf;
    src.connect(audioCtx.destination);
    var now = audioCtx.currentTime;
    if (audioNext < now + 0.05 || audioNext > now + 1.5) { audioNext = now + 0.12; }
    src.start(audioNext);
    audioNext += buf.duration;
  }
  function audioBytes(bytes) {
    var all = new Uint8Array(audioCarry.length + bytes.length);
    all.set(audioCarry);
    all.set(bytes, audioCarry.length);
    var n = all.length & ~1;
    audioCarry = all.subarray(n);
    if (!n) { return; }
    var pcm = new Int16Array(n / 2);
    for (var i = 0, j = 0; i < n; i += 2, j++) {
      var v = all[i] | (all[i + 1] << 8);
      pcm[j] = (v & 0x8000) ? v - 0x10000 : v;
    }
    audioQueue(pcm);
  }
  async function audioPull() {
    while (audioOn) {
      try {
        var res = await fetch('/audio?src=' + audioToken + '&t=' + Date.now(),
          { signal: audioAbort.signal, cache: 'no-store' });
        if (!res.ok || !res.body) { throw new Error('audio ' + res.status); }
        audioCarry = new Uint8Array(0);
        var reader = res.body.getReader();
        while (audioOn) {
          var r = await reader.read();
          if (r.done) { break; }
          audioBytes(r.value);
        }
      } catch (e) {
        if (!audioOn) { return; }
      }
      if (!audioOn) { return; }
      await new Promise(function(r) { setTimeout(r, 800); });
    }
  }
  function audioStart() {
    if (audioOn) { return; }
    var AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) { return; }
    if (!audioCtx) { audioCtx = new AC(); }
    audioCtx.resume();
    audioOn = true;
    audioNext = 0;
    audioAbort = new AbortController();
    soundIcon();
    audioPull();
  }
  function audioStop() {
    if (!audioOn) { return; }
    audioOn = false;
    try { if (audioAbort) { audioAbort.abort(); } } catch (e) {}
    audioAbort = null;
    audioNext = 0;
    if (audioCtx) { try { audioCtx.suspend(); } catch (e) {} }
    soundIcon();
  }
  soundBtn.onclick = function() { if (audioOn) { audioStop(); } else { audioStart(); } showBar(); };
  soundIcon();

  function refresh() {
    fetch('/api/status').then(function(r) { return r.json(); }).then(function(s) {
      if (s.locked) { want = false; stop('Anonymous access is disabled'); return; }
      if (!s.streaming) { want = false; stop('Streaming is stopped'); return; }
      var canHear = !!(s.audio && s.audio.enabled && s.audio.available);
      soundBtn.style.display = canHear ? '' : 'none';
      if (!canHear) { audioStop(); }
      if (!want) { want = true; start(); }
    }).catch(function() {});
  }
  icon();
  applyScale();
  refresh();
  setInterval(refresh, 4000);
})();
</script>
</body>
</html>
"""
}
