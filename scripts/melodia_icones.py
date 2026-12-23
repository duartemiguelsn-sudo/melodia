#!/usr/bin/env python3
"""Troca os desenhos dos ícones (Material Symbols) pelos do Phosphor (MIT).

Uso: python scripts/melodia_icones.py <pasta com regular/ bold/ fill/ do @phosphor-icons/core>
Os nomes no código não mudam; o que não está no mapa fica como estava.
"""
import re
import sys
from pathlib import Path

ICONS = Path(__file__).resolve().parent.parent / "shared/src/commonMain/kotlin/com/metrolist/shared/ui/icons"
MAP = """
AccountCircle user-circle|AddAlert bell-ringing|AddLink link|Album vinyl-record|AutoAwesome sparkle|Backup cloud-arrow-up
BarChart chart-bar|BarChart4Bars chart-bar|Bedtime moon|Bookmark bookmark-simple|Block prohibit|Brightness4 sun|Cached arrows-clockwise
Cast screencast|ChevronRight caret-right|ChevronLeft caret-left|NavigateNext caret-right|Close x|Clear x|CloudUpload cloud-arrow-up|Computer desktop
ContentCopy copy|DarkMode moon|Delete trash|Devices devices|DirectionsCar car|Download arrow-circle-down|DragHandle list|DragIndicator list
Edit pencil-simple|Equalizer equalizer|Extension puzzle-piece|FastForward fast-forward|FavoriteBorder heart!regular|Favorite heart!fill
FormatAlignCenter text-align-center|FormatListBulleted list-bullets|Forum chats|Fullscreen corners-out|FullscreenExit corners-in|GridView squares-four!regular
Group users|Groups users-three|Headphones headphones|History clock-counter-clockwise!regular|MusicHistory clock-counter-clockwise!regular|Home house
HourglassBottom hourglass|Image image|Info info|InsertChart chart-bar|KeepOff push-pin-slash|Key key|VpnKey key|KeyboardArrowDown caret-down!regular
KeyboardArrowUp caret-up!regular|KeyboardArrowLeft caret-left!regular|KeyboardArrowRight caret-right!regular|Language globe|LibraryAdd stack-plus
LibraryAddCheck check-circle|LibraryMusic books|LightMode sun|Link link|Lyrics microphone-stage|MoreVert dots-three!bold|MoreHoriz dots-three!bold
Menu list!regular|MusicNote music-note|NewReleases seal-warning|NotificationsNone bell|OfflinePin check-circle|Palette palette|PeopleOutline users|Person user
PersonAdd user-plus|PersonRemove user-minus|PhoneAndroid device-mobile|PhoneIphone device-mobile|PlayArrow play!fill|Pause pause!fill|SkipNext skip-forward!fill
SkipPrevious skip-back!fill|Podcasts microphone|Radio broadcast!regular|Refresh arrow-clockwise!regular|Repeat repeat!regular|RepeatOne repeat-once!regular
Replay arrow-counter-clockwise!regular|Search magnifying-glass!regular|Security shield-check|Sensors broadcast|Settings gear-six
SettingsBackupRestore clock-counter-clockwise|Share share!regular|Shield shield-check|Shuffle shuffle!regular|SmartDisplay monitor-play|Movie monitor-play
SsidChart trend-up|TrendingUp trend-up|Speed gauge|Star star|Storage hard-drives|SwitchAccount user-switch|Sync arrows-clockwise!regular
ThumbDown minus-circle|Token key|Translate translate|Tune sliders-horizontal|Update clock-clockwise|Upgrade arrow-circle-up|UploadFile upload-simple
Warning warning|Error warning-circle|Watch watch|Description file-text|Add plus!regular|Remove minus!regular|Check check!bold|BrokenImage image-broken
ClosedCaption closed-captioning|PushPin push-pin|QuestionMark question!regular|SearchOff magnifying-glass|SportsEsports game-controller|Tv television
Verified seal-check|Visibility eye|VisibilityOff eye-slash|PictureInPicture picture-in-picture|Lock lock-simple|LockOpen lock-simple-open|Mic microphone
ArrowBack arrow-left!regular|ArrowForward arrow-right!regular|List list!regular|Login sign-in!regular|Logout sign-out!regular|MenuOpen sidebar-simple
OpenInNew arrow-square-out!regular|PlaylistAdd plus-circle!regular|PlaylistPlay queue!regular|QueueMusic queue!regular|VolumeDown speaker-low|VolumeMute speaker-none
VolumeOff speaker-slash|VolumeUp speaker-high
"""
names = dict(e.split() for e in re.split(r"[|\n]", MAP.strip()) if e)
root = Path(sys.argv[1])
ENTRY = re.compile(r'(?:materialSymbol|phosphorIcon)\((\s*name = "([^"]+)",\s*pathData = )"[^"]+"')
left = []


def swap(match):
    style, prop = match[2].split(".")[-2:]
    if prop not in names or style == "SongStatus":
        left.append(match[2])
        return match[0]
    glyph, _, weight = names[prop].partition("!")
    weight = weight or ("fill" if style == "Filled" else "regular")
    suffix = "" if weight == "regular" else "-" + weight
    svg = (root / weight / f"{glyph}{suffix}.svg").read_text()
    path = " ".join(re.findall(r'<path d="([^"]+)"', svg))
    return f'phosphorIcon({match[1]}"{path}"'


for file in sorted(ICONS.glob("MetrolistIcons*.kt")):
    if "Brand" in file.name:
        continue
    text = file.read_text(encoding="utf-8")
    file.write_text(ENTRY.sub(swap, text), encoding="utf-8", newline="\n")
print("sem mapa:", *left)
