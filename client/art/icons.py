#!/usr/bin/env python3
"""Builds the in-game icon atlases from Material Symbols Rounded (Apache 2.0, weight 400, filled unless ":default")."""
import io
import math
import pathlib
import subprocess
import tempfile
import urllib.request

from PIL import Image

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/kromvia/textures/gui/icons"
SIZES = [16, 20, 24, 32, 40, 48, 60, 64, 72, 96, 120, 144]
URL = "https://fonts.gstatic.com/s/i/short-term/release/materialsymbolsrounded/{}/{}/24px.svg"

ICONS = {
    "fps": "speed",
    "cps": "ads_click",
    "ping": "network_ping",
    "coords": "my_location",
    "clock": "schedule",
    "speed": "directions_run",
    "biome": "landscape",
    "day": "calendar_today",
    "server": "dns",
    "memory": "memory",
    "session": "hourglass",
    "pack_display": "layers",
    "light_level": "lightbulb",
    "tps": "monitor_heart",
    "food": "nutrition",
    "compass": "explore",
    "effects": "science",
    "effect_timers": "avg_pace",
    "effect_bars": "view_agenda",
    "armor": "shield",
    "armor_bar": "security",
    "armor_alert": "gpp_maybe",
    "keystrokes": "keyboard",
    "target_hud": "person_search",
    "reach": "straighten",
    "combo": "bolt",
    "item_counter": "tag",
    "durability": "build",
    "bow_charge": "arrow_outward",
    "low_health": "heart_broken",
    "hit_sound": "volume_up",
    "totem_pops": "emoji_events",
    "death_coords": "skull",
    "tab_ping": "lan",
    "crosshair": "point_scan",
    "no_hurt_cam": "videocam_off",
    "low_fire": "local_fire_department",
    "no_pumpkin": "visibility_off",
    "hide_scoreboard": "playlist_remove",
    "scoreboard": "scoreboard",
    "chat_time": "more_time",
    "clear_weather": "sunny",
    "weather": "rainy",
    "irl_weather": "partly_cloudy_day",
    "time_changer": "wb_twilight",
    "toggle_sneak": "toggle_on",
    "auto_sprint": "fast_forward",
    "freelook": "visibility",
    "snaplook": "360",
    "behind_you": "cameraswitch",
    "freecam": "videocam",
    "easy_place": "place_item",
    "zoom": "zoom_in",
    "fullbright": "brightness_high",
    "crash_patch": "healing",
    "no_fog": "blur_off",
    "block_outline": "deployed_code",
    "hit_color": "format_color_fill",
    "hit_particles": "flare",
    "particle_color": "palette",
    "particles": "auto_awesome",
    "target_marker": "target",
    "hit_bubbles": "bubble_chart",
    "hitboxes": "crop_free",
    "visible_damage": "heart_check",
    "damage_tint": "invert_colors",
    "attack_indicator": "swords",
    "old_animations": "history",
    "hand_sway": "waving_hand",
    "hand_position": "pan_tool",
    "trails": "timeline",
    "jump_circles": "adjust",
    "china_hat": "change_history",
    "motion_blur": "motion_blur",
    "screen_colours": "contrast",
    "ambience": "nights_stay",
    "chat_history": "forum",
    "better_chat": "chat",
    "chat_filter": "filter_alt",
    "chat_tools": "handyman",
    "chat_macros": "keyboard_command_key",
    "confirm_disconnect": "logout",
    "bobbing": "swap_vert",
    "custom_fov": "panorama_wide_angle",
    "dimension_gamma": "exposure",
    "inventory": "inventory_2",
    "inventory_scale": "open_in_full",
    "glint": "diamond",
    "nametags": "label",
    "overlays": "filter_none",
    "camera": "photo_camera",
    "stretched": "aspect_ratio",
    "sounds": "equalizer",
    "vanilla_hud": "dashboard",
    "lyrics": "lyrics",
    "music": "music_note",
    "kromvia_players": "group",
    "welcome_guide": "info",
    "play": "play_arrow",
    "pause": "pause",
    "next": "skip_next",
    "previous": "skip_previous",
    "shuffle": "shuffle",
    "health": "favorite",
    "xp": "stars",
    "held_count": "back_hand",
    "nether_coords": "door_open",
    "world_time": "wb_sunny",
    "rotation": "rotate_right",
    "player_count": "groups",
    "free_slots": "grid_view",
    "looking_at": "frame_inspect",
    "move_status": "directions_walk",
    "auto_respawn": "restart_alt",
    "auto_gg": "celebration",
    "hypixel_stats": "bed",
    "repeat": "repeat",
    "repeat_one": "repeat_one",
    "speaker": "speaker",
    "close": "close",
    "elytra": "flight",
    "nearby": "radar",
    "timer": "timer",
    "item_tips": "tooltip",
    "custom_sky": "cloud",
    "smooth_hotbar": "toolbar",
    "totem_pop": "token",
    "kromvia_font": "text_fields",
    "colour_filter": "filter",
    "party_pings": "location_on",
    "frame_report": "query_stats",
    "ghosts": "blur_on",
    "star": "star",
    "star_outline": "star:default",
    "settings": "settings",
    "search": "search",
}


def fetch(symbol: str) -> str:
    name, _, style = symbol.partition(":")
    with urllib.request.urlopen(URL.format(name, style or "fill1"), timeout=20) as r:
        return r.read().decode().replace("<svg ", '<svg fill="#fff" ', 1)


def render(svg: str, size: int, tmp: pathlib.Path) -> Image.Image:
    src = tmp / "icon.svg"
    out = tmp / "icon.png"
    src.write_text(svg)
    subprocess.run(["resvg", "-w", str(size), "-h", str(size), str(src), str(out)], check=True)
    return Image.open(io.BytesIO(out.read_bytes())).convert("RGBA")


def main() -> None:
    names = list(ICONS)
    svgs = {name: fetch(ICONS[name]) for name in names}
    cols = math.ceil(math.sqrt(len(names)))
    rows = math.ceil(len(names) / cols)
    OUT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as t:
        tmp = pathlib.Path(t)
        for size in SIZES:
            atlas = Image.new("RGBA", (cols * size, rows * size), (255, 255, 255, 0))
            for i, name in enumerate(names):
                atlas.paste(render(svgs[name], size, tmp), ((i % cols) * size, (i // cols) * size))
            atlas.save(OUT / f"{size}.png", optimize=True)
    (OUT / "index.txt").write_text(f"{cols}\n" + "\n".join(names) + "\n")
    print(f"{len(names)} icons, {cols}x{rows}, sizes {SIZES}")


if __name__ == "__main__":
    main()
