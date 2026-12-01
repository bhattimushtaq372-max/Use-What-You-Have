package com.dreamedge.usewhatyouhave.presentation.components

import androidx.annotation.DrawableRes
import com.dreamedge.usewhatyouhave.R

/**
 * The icon set, as drawable ids. Every glyph is a single-stroke vector generated from the
 * design prototype's own SVG path data, so it tints cleanly at the call site.
 */
object UwyhIcons {
    // navigation & chrome
    @DrawableRes val ChevronRight = R.drawable.ic_chevron_right
    @DrawableRes val ChevronLeft = R.drawable.ic_chevron_left
    @DrawableRes val ChevronDown = R.drawable.ic_chevron_down
    @DrawableRes val ChevronUp = R.drawable.ic_chevron_up
    @DrawableRes val ArrowRight = R.drawable.ic_arrow_right
    @DrawableRes val Plus = R.drawable.ic_plus
    @DrawableRes val Minus = R.drawable.ic_minus
    @DrawableRes val Close = R.drawable.ic_close
    @DrawableRes val Check = R.drawable.ic_check

    // brand & feature
    @DrawableRes val Sparkle = R.drawable.ic_sparkle
    @DrawableRes val Explore = R.drawable.ic_explore
    @DrawableRes val Home = R.drawable.ic_home
    @DrawableRes val Person = R.drawable.ic_person
    @DrawableRes val Cube = R.drawable.ic_cube
    @DrawableRes val Grid = R.drawable.ic_grid
    @DrawableRes val Leaf = R.drawable.ic_leaf
    @DrawableRes val Recycle = R.drawable.ic_recycle
    @DrawableRes val Flame = R.drawable.ic_flame
    @DrawableRes val Droplet = R.drawable.ic_droplet
    @DrawableRes val Trophy = R.drawable.ic_trophy
    @DrawableRes val Star = R.drawable.ic_star
    @DrawableRes val Heart = R.drawable.ic_heart
    @DrawableRes val HeartFilled = R.drawable.ic_heart_filled
    @DrawableRes val Bookmark = R.drawable.ic_bookmark
    @DrawableRes val BookmarkFilled = R.drawable.ic_bookmark_filled
    @DrawableRes val Lightbulb = R.drawable.ic_lightbulb
    @DrawableRes val Gift = R.drawable.ic_gift
    @DrawableRes val Wand = R.drawable.ic_wand
    @DrawableRes val Shuffle = R.drawable.ic_shuffle
    @DrawableRes val Share = R.drawable.ic_share
    @DrawableRes val Lamp = R.drawable.ic_lamp
    @DrawableRes val People = R.drawable.ic_people

    // controls & utility
    @DrawableRes val Search = R.drawable.ic_search
    @DrawableRes val Funnel = R.drawable.ic_funnel
    @DrawableRes val DotsVertical = R.drawable.ic_dots_vertical
    @DrawableRes val Tune = R.drawable.ic_tune
    @DrawableRes val List = R.drawable.ic_list
    @DrawableRes val ScanFrame = R.drawable.ic_scan_frame
    @DrawableRes val Refresh = R.drawable.ic_refresh
    @DrawableRes val Pencil = R.drawable.ic_pencil
    @DrawableRes val Trash = R.drawable.ic_trash
    @DrawableRes val Clock = R.drawable.ic_clock
    @DrawableRes val Timer = R.drawable.ic_timer
    @DrawableRes val Info = R.drawable.ic_info
    @DrawableRes val BarChart = R.drawable.ic_bar_chart
    @DrawableRes val LineChart = R.drawable.ic_line_chart
    @DrawableRes val Bell = R.drawable.ic_bell
    @DrawableRes val Lock = R.drawable.ic_lock
    @DrawableRes val Shield = R.drawable.ic_shield
    @DrawableRes val Image = R.drawable.ic_image
    @DrawableRes val Camera = R.drawable.ic_camera
    @DrawableRes val Basket = R.drawable.ic_basket
    @DrawableRes val Wallet = R.drawable.ic_wallet
    @DrawableRes val Globe = R.drawable.ic_globe
    @DrawableRes val Theme = R.drawable.ic_theme
    @DrawableRes val Ruler = R.drawable.ic_ruler
    @DrawableRes val Currency = R.drawable.ic_currency
    @DrawableRes val Download = R.drawable.ic_download
    @DrawableRes val Code = R.drawable.ic_code
    @DrawableRes val Dice = R.drawable.ic_dice
    @DrawableRes val Eye = R.drawable.ic_eye
    @DrawableRes val Door = R.drawable.ic_door

    /**
     * Maps a catalogue item's `iconKey` to its glyph. Falls back to the box rather than
     * crashing — a seed typo should show the wrong picture, not take the screen down.
     */
    @DrawableRes
    fun forItem(iconKey: String): Int = when (iconKey) {
        "jar" -> R.drawable.ic_item_jar
        "bottle" -> R.drawable.ic_item_bottle
        "box" -> R.drawable.ic_item_box
        "shirt" -> R.drawable.ic_item_shirt
        "can" -> R.drawable.ic_item_can
        "cork" -> R.drawable.ic_item_cork
        "plank" -> R.drawable.ic_item_plank
        "egg" -> R.drawable.ic_item_egg
        "denim" -> R.drawable.ic_item_denim
        "cd" -> R.drawable.ic_item_cd
        "lid" -> R.drawable.ic_item_lid
        "shoebox" -> R.drawable.ic_item_shoebox
        "rope" -> R.drawable.ic_item_rope
        "pallet" -> R.drawable.ic_item_pallet
        "cup" -> R.drawable.ic_item_cup
        "tub" -> R.drawable.ic_item_tub
        "crate" -> R.drawable.ic_item_crate
        "wire" -> R.drawable.ic_item_wire
        "cap" -> R.drawable.ic_item_cap
        "straw" -> R.drawable.ic_item_straw
        "brush" -> R.drawable.ic_item_brush
        "bag" -> R.drawable.ic_item_bag
        "tray" -> R.drawable.ic_item_tray
        "tube" -> R.drawable.ic_item_tube
        "paper" -> R.drawable.ic_item_paper
        "sock" -> R.drawable.ic_item_sock
        "towel" -> R.drawable.ic_item_towel
        "frame" -> R.drawable.ic_item_frame
        "stick" -> R.drawable.ic_item_stick
        "clip" -> R.drawable.ic_item_clip
        "board" -> R.drawable.ic_item_board
        "bulb" -> R.drawable.ic_item_bulb

        // Furniture and fittings. The original set was packaging — jars, boxes, bottles —
        // so every chair, bin and bucket in the catalogue fell through to the box glyph and
        // a kitchen full of different things rendered as fourteen identical boxes.
        "chair" -> R.drawable.ic_item_chair
        "table" -> R.drawable.ic_item_table
        "bin" -> R.drawable.ic_item_bin
        "pan" -> R.drawable.ic_item_pan
        "bucket" -> R.drawable.ic_item_bucket
        "ladder" -> R.drawable.ic_item_ladder
        "mirror" -> R.drawable.ic_item_mirror
        "door" -> R.drawable.ic_item_door
        "bed" -> R.drawable.ic_item_bed
        "tyre" -> R.drawable.ic_item_tyre
        "umbrella" -> R.drawable.ic_item_umbrella
        "fan" -> R.drawable.ic_item_fan
        "wheel" -> R.drawable.ic_item_wheel
        "shelf" -> R.drawable.ic_item_shelf
        "cushion" -> R.drawable.ic_item_cushion
        "pot" -> R.drawable.ic_item_pot

        else -> R.drawable.ic_item_box
    }

    /** Challenge and achievement glyphs, keyed the same way from `challenges.json`. */
    @DrawableRes
    fun forBadge(iconKey: String): Int = when (iconKey) {
        "flame" -> Flame
        "jar" -> R.drawable.ic_item_jar
        "box" -> R.drawable.ic_item_box
        "wand" -> Wand
        "clock" -> Clock
        "leaf" -> Leaf
        "star" -> Star
        "heart" -> Heart
        "recycle" -> Recycle
        "wallet" -> Wallet
        "trophy" -> Trophy
        else -> Star
    }
}
