# andWebCam documentation

This document describes the running app: its settings, motion system, storage,
certificates and HTTP API. See [README.md](README.md) for installation and a
quick start.

## Overview

The app is a foreground service with four parts:

- a camera capture thread producing JPEG frames;
- an HTTPS server serving an MJPEG stream, a web UI and JSON endpoints;
- an MP4 recorder with a rolling pre-roll buffer;
- a motion analyser that detects objects, matches them to zones and triggers
  recordings.

The main HTTPS listener defaults to port **8443**. A second listener on port
**8444** can present a Let's Encrypt certificate when one is configured. The
service advertises `<name>.local` over mDNS by default.

The web UI has three panes: **settings** (gear), **recording** and **motion**.
If the admin page path is blank, the admin UI is served at `/`; otherwise `/`
is a bare webcam viewer and the admin UI is at `/<admin path>`.

### Authentication

The username is `admin`. On first run a random password is generated and shown
on the phone screen; after it is changed in the UI it is stored as a PBKDF2
hash and is no longer displayed. The web UI uses a login form; scripts can use
HTTP basic auth or a session cookie. Anonymous view-only access is off by
default.

### Permissions

Asked for together on first launch: camera, notifications (Android 13+) and
microphone. The microphone is needed for live sound and for sound in
recordings; both are off by default, but Android shows its microphone
indicator whenever the mic is actually open.

## The live picture

Above the picture, **Fit** shows the whole frame, **W** and **H** fit it to the
width or the height, and **1:1** shows one camera pixel per screen pixel.
Anything larger than its space can be dragged to look around. The scroll
wheel zooms in and out around the pointer, starting from the whole frame;
over the picture it never scrolls the page — once the whole frame is back,
the wheel simply does nothing. This zoom belongs to the browser, not the
camera: it changes nothing on the phone, applies only to this viewer, and
resets when a different fit is chosen. Zones and motion boxes are drawn over
the picture as it is currently shown.

## Status bar

The page header shows four cells.

- **Status** — the service state: streaming, motion, and a running recording
  with its elapsed time.
- **Video** — the resolution, the actual and configured frame rate, and which
  camera is in use.
- **Battery** — percentage, charging state and battery temperature (omitted if
  the phone does not report one).
- **Viewers** — how many connections are watching the stream.

While a recording runs, a red dot (🔴) follows the name in the browser tab's
title, so a tab left in the background shows that the phone is still
recording. A title is plain text: the dot is an emoji, which is as large and
as red as a tab can be made.

## Settings reference

### Camera

Most camera settings apply as soon as they are changed.

| Setting | Default | What it does |
| --- | --- | --- |
| Camera | Back | Front or back camera. |
| Resolution | Auto | Any size the camera supports. Changing it restarts the camera. |
| Frame rate | 15 fps | Capture rate. Rates at or above the sensor's slowest come from the camera and cap the pipeline itself, which is the largest power saving in the app (see [Power and battery](#power-and-battery)). The slow rates — 1, 2, 3, 5, 10 — are for when a few high-quality frames matter more than motion: at 3 fps the sensor still runs at its own nearest rate and surplus frames are dropped in software, so power is unchanged, but the bandwidth and encoder load fall with the frame count, which is what makes very large resolutions practical. |
| JPEG quality | 80 | 10–100. Higher quality gives larger frames and more network traffic. |
| Camera zoom | 1× | Digital zoom, up to the camera's maximum. This is the camera's own zoom, which the recording shares; zooming the live picture with the wheel belongs to the viewer and changes nothing here. |
| Streaming scale | 50% | 25 / 50 / 75 / 100. Only the viewer's stream is downscaled, and only while somebody is watching. Recordings and motion analysis always use the full camera frame. Lower values reduce the phone's encoding and network load. |
| Orientation | Landscape | Landscape, Portrait, Landscape 180 or Portrait 270. Applied as EXIF rotation, so browsers and ffmpeg need no transcoding. |
| Torch / LED | Off | Turns the camera flash on where it is available. |
| Enable audio | Off | Adds a Sound button to the pages and puts an AAC track in recordings, with the same pre-roll as the video. The microphone is open whenever streaming is on, so Android shows its indicator; turning this off disconnects any listeners and ends that immediately. |

### Live sound

Each viewer presses the Sound button, because browsers do not allow audio to
start without a gesture. The page reads a raw 16 kHz mono PCM stream from
`/audio` and plays it through the browser's AudioContext, keeping about
200 ms of buffer. The button turns blue while listening; pressing it again
mutes.

With **Enable audio** on, the microphone is open for the whole time streaming
is on (recordings want a pre-roll of sound), and closes a few seconds after
streaming stops. If the setting is turned off, any listeners are disconnected
immediately. The phone asks for the microphone permission on first run
alongside the camera. If the permission is refused, the Sound button is not
offered and `/api/status` reports why in `audio.error`.

Access follows the video: anyone who may watch may also listen, and the relay's
viewing password covers both. Over the public proxy the phone uploads one audio
stream per camera and the relay fans it out, just like the video.

Bandwidth is 32 KB/s per listener (256 kbit/s).


### Access

| Setting | Default | What it does |
| --- | --- | --- |
| Allow anonymous view-only access | Off | Lets anyone on the LAN watch the stream and read status without logging in. All controls remain admin-only. |
| Admin page path | Random on first run | 1–32 lowercase letters, digits or hyphens. A blank value puts the admin UI at `/` and disables the public viewer. Changing it changes the URL used to reach the admin page. |

The **Public proxy** section has three further settings:

| Setting | Default | What it does |
| --- | --- | --- |
| Public URL | Empty | The public address of this camera, e.g. `https://cam2.yourhost.com/`. Blank disables the proxy. |
| Proxy token | Generated on first run | Shared secret sent to the relay. Copy it into the relay's token file; the relay rejects a different token. It is kept even when the Public URL is blank, and is shown in this field (masked) or in `publicFeed.token` from `/api/status` for admins. |
| Viewing password | Empty | If set, the relay asks for HTTP Basic auth before serving this camera. Blank means no relay-level password; the app's own admin password still applies. |

### Public proxy

andWebCam is able to make an **outbound** HTTPS connection, so no inbound ports
or port forwarding are needed and the camera works behind CGNAT. However, this
requires an external Apache server, so forwarding a port to the phone is
preferable if that option is available.

Apache on the public host terminates TLS and forwards requests to a small relay
daemon on loopback. The relay asks the phone to replay each request against the
phone's own local web server and streams the response back. The whole UI is
available remotely, not just the video. Apache is used in the example setup, but
nginx works too with the equivalent proxy rules in the relay's README.

Each camera has its own DNS record and its own name in the Apache vhost:
`cam2.yourhost.com` maps to camera ID `cam2`. Do not use a wildcard DNS record or
a `*.yourhost.com` `ServerAlias`: Apache matches vhosts in config order and does
not prefer an exact name over an earlier wildcard, so a wildcard camera vhost
would capture `mail`, `www` and every other hostname under the domain. The TLS
certificate may still be a wildcard; only the DNS records and vhost names need to
be explicit. When the phone is offline the relay serves a short "Camera offline"
page with a five-second refresh. While the proxy is enabled the camera stays
open; no data is sent until a browser connects through it.

The relay lives in `tools/camrelay` in the source tree and has its own README
covering the Apache configuration, the systemd unit and the wire protocol. The
wildcard certificate uses Let's Encrypt DNS-01 and must be renewed with the
same certbot command — automatic renewal needs a DNS provider plugin and an
auth hook.

As with any remote admin access, use a strong admin password and keep the
proxy token private. The relay adds an optional viewing password in front of
the whole site; the app's own login remains the second layer.

### Service

These take effect when **Apply service settings** is pressed.

| Setting | Default | What it does |
| --- | --- | --- |
| Name | `andwebcam` | The mDNS hostname, `<name>.local`. |
| HTTPS port | 8443 | The main listener. Changing it changes the URL used to reach the app. |
| Start streaming when the service starts | On | If off, streaming is started from the web UI. |
| Advertise on the LAN (mDNS) | On | Publishes `<name>.local`. Turning it off stops the responder immediately. |

### Recording pane

| Setting | Default | What it does |
| --- | --- | --- |
| Cap, percent of free space | 10 | Recordings may use this percentage of the volume's free space. Oldest videos are deleted first; a running recording stops if it cannot stay under the cap. |
| Recording bitrate, Mbit/s | auto (0) | The recording encoder's target rate; 0 leaves it automatic, scaling with the resolution and the frame rate at about a sixth of a bit per pixel per frame — 5.2 Mbit/s at 1080p 15 fps. Keyframes follow the frame rate (about one in fifteen frames), so a slow recording spends its budget on the picture rather than on headers. A set rate is used as given, 0.1–100, in constant-bitrate mode: it is spent per second of video, so the file size follows the duration and a higher frame rate shares the same budget across more frames — the auto rate is what keeps quality per frame even as the frame rate changes. Encoders that cannot run CBR fall back to a looser VBR that treats the target as a hint. A change applies to recordings started afterwards, not to one that is running. |

Above the seek strip the player shows what the file really is: its resolution,
and the frame rate read from the file itself — samples over track seconds —
which is the rate the encoder actually delivered. A recording made at a rate
the encoder could not sustain (a 12 MP picture is converted for the encoder
in software, at roughly three frames a second) shows the smaller rate, not
the one configured.

**Record** starts a file and **Stop** finishes it. The recorded file includes
the previous 10 seconds (or whatever the pre-roll setting is) because the phone
keeps a rolling buffer of the frames it was already streaming. Every frame
reaches the recorder through the camera's JPEG encoder, so the **JPEG quality**
setting bounds what any recording bitrate can keep: a low quality arrives
blocky no matter how many bits the encoder is given, and a high quality is
wasted if the bitrate throws the detail away again. With **Enable
audio** on, the same window of microphone audio is encoded as a 32 kbit/s AAC
track in the same MP4, and live sound can be used at the same time; recordings
are silent when the setting is off. Recording needs streaming to be on;
turning streaming off ends a running recording. The storage location is chosen
once on the phone screen. Files are written to `video/` inside it as
`video-YYYYMMDD-HHMMSS.mp4`, or `zoneN-YYYYMMDD-HHMMSS.mp4` for motion
recordings. The pane lists, plays and deletes them.

The list shows when each recording started, how long it ran and how big it is;
the file name is the row's tooltip. Playing one opens a small player:
**Previous** and **Next** step through the recordings in time — next to the
newer one, previous to the older — and the list scrolls so the one playing
keeps three rows of space above and below it. A click on the picture pauses or
resumes it, and clicking anywhere outside the picture closes the player.

The player has its own transport bar — play/pause, a seek strip, the position
readout, mute and full screen; the keyboard's space and arrow keys work too.
The strip is the player's ruler: its left end is the first frame of the file
and its right end the last, so a position on it always means the same thing as
the readout beside it. A motion recording begins with its pre-roll, so a
yellow tick marked **motion** sits on the strip that many seconds in, and the
**Motion** button jumps straight to it. The tick uses the pre-roll the clip
was recorded with, not the current setting, so changing the setting later does
not move it. Recordings started by hand have no trigger and no tick. The
browser's own player controls are not used, because their seek bar does not
span the video's width and a marker over the picture could never be lined up
with it.

**Zoom** is drawn rather than scrolled: press the crop button in the player's
bar and drag a box over the picture, and the player fills itself with that
box. The picture is never stretched, so the box's longer side fills the frame
and its shorter side shows a little more than was drawn; drawing a second box
zooms further in, and **Zoom out** goes straight back to the whole frame.
With a mouse the wheel does the same job without drawing: it zooms in and out
around the pointer, starting from the whole frame, and the crop button is what
a touch screen has instead. While zoomed, dragging the picture pans it — the
pointer becomes a hand — without ever pulling an edge into view, and a press
that does not move still plays or pauses. The zoom belongs to the visit: it
survives stepping to the next or previous recording, and is cleared when the
player closes. Escape abandons a box that is being drawn before it leaves the
player.

**Snapshot** in the player's bar saves the frame on screen as a JPEG. It is
taken from the file at its own resolution, not from the scaled-down picture
in the window, and is cropped to the area the player is showing. The name says
which clip and where in it: `zone1-20261209-101112-at-0m05s.jpg`.

### Upload recordings

Finished recordings can be copied to an SSH server over SFTP. Uploading is
independent of local recording: a file is always written to the phone first,
and a failed upload only delays the copy. Enable it in the collapsible **Upload
recordings** section of the settings pane.

| Setting | Default | What it does |
| --- | --- | --- |
| Upload finished recordings | Off | Turns the uploader on. Turning it off stops new attempts; files stay queued. |
| Server | - | Host name or address of the SSH server. |
| Port | 22 | SSH port. |
| User | - | The account to sign in as. |
| Sign in with | Private key | **Private key** pastes an OpenSSH/PEM key; **Password** uses the saved password. |
| Password | - | Used with password sign-in. Blank keeps the saved one. |
| Private key | - | The whole key file. Blank keeps the saved one. |
| Key passphrase | - | Only if the key is encrypted. Blank keeps the saved one. |
| This camera's own folder | - | Absolute path on the server, for example `/var/local/andWebCam/cam2`. |
| Upload videos | On | Send finished MP4s. |
| Upload the still that started each recording | On | Send the JPEG captured at the moment a motion zone fired. Manual recordings have no still. |
| Upload speed limit, KB/s | 0 | Throttles the upload; 0 is unlimited. |
| Date folders | Off | Add Year, then Month, then Day subfolders inside the camera folder. Month requires Year, and Day requires both. |
| Delete old files on the server after uploading | Off | Remotely delete files this app wrote when the age or size limit is exceeded. |
| Keep files for at most (days) | 30 | 0 turns the age limit off. |
| Keep this folder under (GB) | 20 | 0 turns the size limit off. |

**Each camera must have its own folder. Never point two cameras at the same
folder:** cleanup deletes the oldest files it finds, and a shared folder would
let one camera remove another's recordings.

Files are named `YYYYMMDD-HHMMSS-video.mp4` and `YYYYMMDD-HHMMSS-zoneN.mp4`,
with the matching still as `.jpg` using the same timestamp and zone. By default
they sit directly in the camera folder; the date option nests them as
`/2026/12/06/…`. Uploads go one at a time, stills first, and an interrupted
file resumes from the bytes already sent. A video is retried with a growing
delay until it is uploaded or deleted locally, and the queue survives app
restarts and reboots. A still is deleted from the phone once it is on the
server. A still belongs to the video its trigger started, so deleting the video
deletes the still as well, including one that is still waiting to be uploaded;
stills left behind by videos deleted while the app was down are cleared when it
next starts. In the recording list, a video's size is shown in subdued green
once it has been uploaded and subdued red while it is still waiting (and stays
plain when uploads are off); hovering it says which. Downloading a video is
done from the player's bar, not the list.

The first connection shows the server's SSH host-key fingerprint. Compare it
with the server, then press **Trust host key**; a later change is refused until
it is trusted again. Credentials are encrypted with a key held by the Android
Keystore, so a restored backup on another phone asks for them again.

Remote cleanup is optional. Leave it off to prune with your own script on the
server instead; when it is on, the phone deletes only files matching this app's
name pattern, oldest first, and only after an upload finishes. Local retention
(the recording cap) is unaffected and continues to delete the oldest local
files even while uploads are failing.

Uploads stop while the battery is below 20% and resume on their own above it;
the queue keeps being counted either way. See [Power and battery](#power-and-battery).

### Motion pane

| Setting | Default | What it does |
| --- | --- | --- |
| Detector | Cell grid | **Cell grid** is the built-in detector. **Object tracking** uses OpenCV; it needs the arm64 native library, and the app falls back to the grid with a visible error if the library cannot load. |
| Reject lighting changes | On | OpenCV only. Rejects changes that keep the background's texture, such as headlights, reflections and exposure steps. |
| Pre-roll buffer size | 10 s | 0–30 seconds of frames kept in memory before a trigger and included in motion recordings. The rings hold exactly seconds × fps frames (and the matching sound), so both tracks start together. Larger values use more RAM. |
| Post-motion recording | 30 s | 5–300 seconds of quiet after the last motion before a motion recording ends. |
| Sensitivity | 85 | 0–100, higher is more sensitive. For the grid it is the brightness change a cell needs. For OpenCV it sets the foreground threshold and the smallest blob considered, so raising it lets smaller, more distant objects be detected at the cost of more noise. |
| Grid count | 32 | Grid only. Cells across the long edge of the frame; higher values see finer detail and more sensor noise. |
| Activation zones | None | Polygons drawn on the video. Each zone has an object-size range; an object inside the zone and within that range starts a recording. |

**Start motion** arms detection. Arming survives restarts as long as a storage
location has been chosen. While the motion pane is open its polling holds a
10-second camera lease, so boxes are drawn even when motion is disarmed; the
poll refreshes the lease and closing the pane releases the camera and wake
lock.

## Motion detection in detail

Analysis runs roughly five times a second on a 320-pixel-wide frame, regardless
of the stream's resolution or scale.

**Cell grid** divides the frame into cells, compares each cell against a
background estimate and groups changed cells into objects.

**Object tracking** uses OpenCV: MOG2 background subtraction, a small opening
and dilation plus a short horizontal closing to rejoin objects that pass behind
thin foreground stems, contour filtering, and the lighting gate. Between ticks
a track is matched to the candidate nearest its *predicted* position — its last
box moved on by the velocity it has been measured at — with a gate that scales
with the object's own size. That keeps a fast car trackable without letting
unrelated blobs inherit each other's identity. A track needs two sightings
before it can fire a zone. Boxes carry an id that identifies the objects
currently on screen; ids restart when nothing is being tracked.

### Zones and object size

Zones are polygons in normalized frame coordinates, so they keep working when
the camera resolution changes. Each zone's single slider has two handles:

- the light handle is the **minimum** object size (always at least 1);
- the dark handle is the **maximum**; **100 means no upper limit**.

Dragging one handle into the other carries it along, keeping a small gap. The
zone's live level is the largest object currently inside it, and the zone fires
on that same value — so the fill turning red corresponds to a recording
starting. Object boxes are red only when that object would trigger a zone;
otherwise they are cyan. The box id is drawn above the box.

A zone counts an object only when the object's **moving pixels** — not its
bounding box — lie inside the polygon, and only while the object is backed by a
fresh detection on that tick. A car whose rectangle clips a footpath zone but
whose body does not, and a box left over from an object that has gone, both
stop counting. The cell-grid detector has no motion mask, so it falls back to
the blob's centre.

The size scale is logarithmic between the smallest detectable blob and 12% of
the frame, giving useful resolution at the small end. Because zones are
sampled several times a second, a fast object can cross a very small zone
between samples; make zones large enough along the expected path.

Zones are stored as `aspect;min:max:x,y,...;...`. Older zone strings with no
maximum are read as `100`.

A zone firing is what starts a recording, and it is also the only activity
that keeps one running. While a motion recording is active, the service checks
once a second: if any zone is firing, the **Post-motion recording** timer is
reset to its full length; if no zone has fired and the timer has expired, the
recording stops. Movement outside every zone, or inside a zone but outside its
size range, does not extend the recording. Disarming motion also stops zones
firing, so the current recording ends after the remaining quiet period.

### Debug table

The debug table under the zone list is hidden until **Show debug** is pressed.
Newest events are first. Its columns are:

| Column | Meaning |
| --- | --- |
| time | Time of the analysis tick. |
| all | Overall motion level. |
| chg | Changed cells / cells compared. |
| shift | Frame shift. |
| peak | Peak pixel change. |
| big | Largest level in any zone. |
| light | Lighting and shadow rejections. |
| zones | Largest level in each zone, e.g. `z1=0 z2=12`. |
| reject | Zones rejecting that object on size, with the size in slider units, e.g. `z3 47 (>)` or `z3 2 (<)`. |
| match | Zones whose size criteria were met. |
| trig | Zones that actually started a recording. |

A line is recorded when the overall level rises by more than two points, and
always when a recording starts.

## Power and battery

A phone that goes flat at a remote site is worse than a late video, so three
things give way before that happens. The guard reads the sticky battery
broadcast every ten seconds and only moves on whole percentage points, so a
level sitting on a threshold cannot flap the camera.

| Battery | What changes |
| --- | --- |
| below 30% | OpenCV detection looks only inside the activation zones. Each zone keeps its own background and the work is proportional to the area its bounding box covers; on this camera the two zones are about a quarter of the frame, so three quarters of the per-tick work is skipped. The two modes keep separate backgrounds, so a switch starts fresh. While this is on, boxes outside the zones disappear from the pane and an object is only noticed once it is inside a zone. The cell-grid detector ignores this and always looks at the whole frame. |
| below 20% | Uploads stop. The queue is still counted, so the page keeps showing what is waiting, but nothing connects. |
| below 10% | Motion is switched off and the camera closes unless somebody is watching. It comes back at 20%. The pause is remembered across a restart, so a phone that died below the threshold does not start monitoring again until it is charged. A manual **Start motion** cancels the guard's claim. |

Two elsewhere-unrelated settings also matter:

* **Frame rate** is a cap on the camera pipeline, not only on the frames
  delivered. The sensor, ISP and JPEG encoder run at the requested rate; left
  to run flat out at 1080p this phone produced about 28 fps and the app threw
  half of them away. In poor light the tightest range can deliver slightly less
  than requested (12–14 fps for 15) because auto-exposure trades frames for
  brightness. That holds only down to the sensor's slowest range (15 fps on
  this phone): a slower setting keeps the sensor at 15 and drops the surplus
  in software, so it saves bandwidth but no power.
* Recordings are encoded at about 0.17 bits per pixel per frame — roughly
  5.2 Mbit/s at 1080p15 — rather than the quarter-bit setting used before,
  which bought quality the scene does not need and filled both the card and
  the uplink.

## HTTPS and certificates

On first start the phone generates a small self-signed root authority and a
server certificate signed by it. Browsers warn about the self-signed identity;
the SHA-256 fingerprint shown on the phone screen is the way to confirm it.
`/cert` serves the root PEM, which can be trusted once on a computer to remove
the warning. A new identity is generated if the hostname changes or after ten
years.

The **Public certificate** section configures an optional Let's Encrypt
certificate and DuckDNS updates:

| Setting | Default | What it does |
| --- | --- | --- |
| Let's Encrypt certificate | On | Issues and serves a public certificate on the public HTTPS port. Turning it off immediately returns the main listener to the self-signed identity. |
| DuckDNS address updates | On | Keeps the DuckDNS A record pointed at the phone. Independent of the certificate. |
| Domain | Empty | DNS name the certificate is issued for. |
| DuckDNS token | Empty | API token; never sent to a browser. |
| Validation | DNS (DuckDNS TXT) | DNS-01, or HTTP-01 with an external port 80 forwarded to the HTTP challenge port. |
| Publish address | Phone's LAN address | Which address DuckDNS publishes: LAN, WAN or none. |
| Use staging | Off | Use Let's Encrypt's test certificates. |
| HTTP challenge port | 8080 | Internal port for HTTP-01 validation. |
| Public HTTPS port | 8444 | Listener that presents the Let's Encrypt certificate. |

**Save certificate settings** stores the configuration; **Renew certificate**
requests or renews the certificate. Renewal and on/off switches take effect
without restarting the server, so logged-in sessions survive.

## Logs, storage and updates

The app can read its own log entries, so without adb:

```
curl -k -u admin:PASSWORD 'https://andwebcam.local:8443/api/log?lines=500'
```

Add `?all=1` for the framework's own messages. **Download log** in the settings
pane does the same thing in a browser.

Choosing a storage location on the phone starts a mirrored log at
`logs/andwebcam.log`, which grows over time and rotates at about a megabyte. A
crash also writes `crash-*.txt` in the same folder. The grant survives reboots;
clearing the location stops mirroring but leaves the files already written.

**Update software** installs an uploaded APK, or:

```
curl -k -u admin:PASSWORD --data-binary @andWebCam.apk \
     https://andwebcam.local:8443/api/update
```

The APK must be andWebCam, signed with the same key and not older. With device
owner it installs silently; otherwise Android shows its install dialog on the
phone. The result is kept across the restart and shown in the settings pane.
Expect the address to stop answering for around half a minute.

**Restart service** restarts the app. **Restart phone** needs device owner:

```
adb shell dpm set-device-owner net.andwebcam/.AdminReceiver
```

## HTTP API

Most endpoints require the admin role. Viewer-safe ones work with anonymous
access enabled or with viewer credentials.

| Endpoint | Purpose |
| --- | --- |
| `GET /` | Public viewer when the admin path is set; otherwise the admin page. |
| `GET /<admin path>` | Admin page shell. |
| `GET /video` | MJPEG stream. |
| `GET /audio` | Live sound: 16 kHz mono PCM16, delimited by the connection closing. Requires the Live sound setting. |
| `GET /snapshot` | One JPEG; requires streaming to be on. |
| `GET /cert` | Self-signed root certificate in PEM format. |
| `GET /api/status` | Camera state. Admins also get version, build and admin path. |
| `POST /api/login`, `POST /api/logout` | Session login and logout. |
| `POST /api/settings` | Apply camera and service settings. |
| `POST /api/password` | Change the admin password. |
| `POST /api/cert/save`, `POST /api/cert/issue` | Save certificate settings, renew the certificate. |
| `GET /api/cert`, `GET /api/cert/pem` | Certificate status, self-signed public certificate. |
| `POST /api/service/restart`, `POST /api/reboot` | Restart the app or the phone. |
| `GET /api/log?lines=N&all=1` | Log lines from this boot. |
| `POST /api/diag` | Camera diagnostic report (`mode`, `seconds`, `resolution`). |
| `POST /api/update` | Install an APK sent as the raw request body. |
| `GET /api/record/list` | Recording list and storage usage. |
| `POST /api/record/start`, `POST /api/record/stop` | Manual recording. |
| `POST /api/record/cap` | Recording cap (`percent`). |
| `POST /api/record/delete`, `POST /api/record/delete-all` | Delete recordings (`name`). |
| `GET /video/file?name=FILE` | Download a recording; supports byte ranges. |
| `GET /video/frame?name=FILE&at=SECONDS` | One frame of a recording as a JPEG, decoded on the phone. `?frame=N` (zero-based sample) is the alternative to `at`; the response's `X-Frame-Sample` says which sample came back. |
| `POST /api/motion/set` | Arm or disarm motion (`enabled`). |
| `GET /api/motion/list?since=MS` | Zones, live boxes and events since a millisecond timestamp. Also refreshes the motion pane's camera lease. |
| `POST /api/motion/zones` | Replace the zone specification as plain text. |
| `POST /api/motion/quiet`, `POST /api/motion/preroll` | Quiet period and pre-roll buffer (`seconds`). |
| `POST /api/motion/level`, `POST /api/motion/grid` | Sensitivity (`level`) and grid count (`grid`). |
| `POST /api/motion/detector` | Detector (`detector`) and lighting gate (`lightGate`). |
| `POST /api/motion/preview` | Hold or release a camera preview lease (`on`). |

A single frame for analysis — the one that triggered a motion recording, say —
comes straight from the phone without downloading the clip:

```
curl -sk -u admin:PASSWORD "https://andwebcam.local:8443/video/frame?name=zone1-20261213-101112.mp4&at=12" -o frame.jpg
```

`at` is seconds from the file's start, `frame=N` the zero-based sample number,
and the clip's own frame rate — in `/api/record/list`, next to each recording's
pre-roll seconds — converts between them. A motion recording's trigger sits at
its pre-roll seconds: the clip's own figure is the `preRoll` in `/api/record/list`,
and the current setting is `preRoll` in `/api/status`, so the frame to check is
about `preRoll × fps`, plus a second or two for the trigger's own confirmation
delay.

## Consuming the stream on a computer

Fetch and trust the phone's root certificate, then use ffmpeg. The reconnect
options and certificate options must come before `-i`:

```
curl -sk https://andwebcam.local:8443/cert -o andwebcam.pem
ffmpeg -ca_file andwebcam.pem -tls_verify 1 \
       -reconnect 1 -reconnect_streamed 1 -reconnect_delay_max 2 \
       -i https://admin:PASSWORD@andwebcam.local:8443/video \
       -c:v rawvideo -pix_fmt yuv420p -f v4l2 /dev/video10
```

MJPEG needs no transcoding on the phone. With `/` as the public viewer, the
control bar is hidden until the pointer moves or the screen is tapped, and
auto-hides again after a few seconds.
