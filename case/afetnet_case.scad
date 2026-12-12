// AfetNet node case (ESP32-S3 board + E22 + OLED stack). OpenSCAD, parametric.
// Measurements from photos with a ruler: CHECK the ones marked VERIFY with
// calipers before printing. All in mm. Render: set PART, F6, export STL.
PART = "both";          // "base", "lid" or "both"

// ---- the electronics (VERIFY) ----
board_l   = 63;   // ESP32 board length (USB end to antenna end)       VERIFY
board_w   = 26;   // ESP32 board width                                  VERIFY
pcb_t     = 1.6;
row_pitch = 22.86;// distance between the two header-pin rows (centres) VERIFY
pin_span  = 56;   // length of one 22-pin row (21 x 2.54 + 2.6)
pin_drop  = 6;    // pins sticking out below the black plastic spacer   VERIFY
spacer_t  = 2.5;  // black plastic header spacer under the board
stack_h   = 21;   // from top of the ESP32 PCB to top of the OLED       VERIFY
usb_w = 9.5; usb_h = 3.4; usb_z = 1.7;   // USB-C plug body; centre above PCB top

// OLED window, measured from the board's USB edge / board centre line
win_l = 32; win_w = 18;                // generous window around the glass
win_from_usb = 22;                     // window centre from USB edge     VERIFY
win_y_off = 0;                         // + moves toward the cable side

// ---- case ----
tol      = 1.0;   // gap around the board (generous)
wall     = 2.0;
floor_t  = 2.0;
cable_gap = 6;    // extra room at the short end opposite the USB, for the wires
lid_t    = 2.0;
lip_h    = 3.0;   // lid lip that drops into the base
fit      = 0.35;  // lid lip clearance
slot_w   = 2.8;   // pin slots: 0.64 mm pins + generous tolerance

// antenna pad on the outside of the long wall opposite the cables
ant_l = 46; ant_w = 12; ant_t = 1.2;   // PCB antenna is about 40 x 10
ufl_d = 6;  ufl_from_usb = 34;         // hole for the u.FL plug + cable  VERIFY

// ---- derived ----
in_l = board_l + 2*tol + cable_gap;
in_w = board_w + 2*tol;
rail_h = pin_drop + 0.5;
pcb_z  = floor_t + rail_h + spacer_t;           // bottom of the PCB
in_h   = rail_h + spacer_t + pcb_t + stack_h + 1;
out_l = in_l + 2*wall; out_w = in_w + 2*wall; out_h = floor_t + in_h;
bx = wall + tol;                                 // board origin x (USB end)
by = wall + tol;                                 // board origin y (antenna side)
bcy = by + board_w/2;                            // board centre line

module base() {
  difference() {
    union() {
      difference() {
        cube([out_l, out_w, out_h]);
        translate([wall, wall, floor_t]) cube([in_l, in_w, in_h + 1]);
      }
      // two rails the header pins plug into
      for (s = [-1, 1])
        translate([bx + (board_l - pin_span)/2 - 1, bcy + s*row_pitch/2 - 3, floor_t - 0.01])
          cube([pin_span + 2, 6, rail_h]);
      // antenna pad on the outside of the y=0 wall
      translate([(out_l - ant_l)/2, -ant_t, (out_h - ant_w)/2]) cube([ant_l, ant_t + 0.01, ant_w]);
    }
    // pin slots
    for (s = [-1, 1])
      translate([bx + (board_l - pin_span)/2, bcy + s*row_pitch/2 - slot_w/2, floor_t])
        cube([pin_span, slot_w, rail_h + 1]);
    // USB-C opening in the end wall (x = 0)
    translate([-1, bcy - (usb_w + 3)/2, pcb_z + pcb_t + usb_z - (usb_h + 3)/2])
      cube([wall + 2, usb_w + 3, usb_h + 3]);
    // u.FL hole through the antenna wall and pad
    translate([bx + ufl_from_usb, wall + 1, (out_h + ant_w)/2 + ufl_d/2 + 2])
      rotate([90, 0, 0]) cylinder(d = ufl_d, h = wall + ant_t + 3, $fn = 32);
  }
}

module lid() {
  difference() {
    union() {
      cube([out_l, out_w, lid_t]);
      translate([wall + fit, wall + fit, lid_t - 0.01])
        difference() {
          cube([in_l - 2*fit, in_w - 2*fit, lip_h]);
          translate([1.2, 1.2, -1]) cube([in_l - 2*fit - 2.4, in_w - 2*fit - 2.4, lip_h + 2]);
        }
    }
    // screen window (lid is printed upside down: lip up)
    translate([bx + win_from_usb - win_l/2, bcy + win_y_off - win_w/2, -1])
      cube([win_l, win_w, lid_t + lip_h + 2]);
  }
}

if (PART == "base" || PART == "both") base();
if (PART == "lid"  || PART == "both") translate([0, out_w + 10, 0]) lid();
