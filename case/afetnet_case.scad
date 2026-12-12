// AfetNet handheld node case (ESP32-S3 board + E22 + OLED stack). OpenSCAD.
// Rugged-handheld look: rounded body, chevron grip grooves, chamfered screen
// window, flat antenna fin on top for the stick-on PCB antenna.
// All in mm. Values marked VERIFY come from ruler photos: check with calipers.
PART = "both";          // "base", "lid" or "both"

// ---- electronics (VERIFY) ----
board_l   = 63;   // ESP32 board length (USB end -> other end)          VERIFY
board_w   = 26;   // ESP32 board width                                  VERIFY
pcb_t     = 1.6;
row_pitch = 22.86;// distance between the two header-pin rows (centres) VERIFY
pin_span  = 56;   // length of one 22-pin row
pin_drop  = 6;    // pins sticking out below the black spacer            VERIFY
spacer_t  = 2.5;  // black plastic header spacer
stack_h   = 21;   // top of ESP32 PCB to top of OLED                    VERIFY
usb_w = 9.5; usb_h = 3.4; usb_z = 1.7;     // USB-C plug; centre above PCB top
SCREEN = "0.96";   // "0.96" (SSD1306 node) or "1.3" (Waveshare SH1106 base)
// window = the screen's lit area + 1 mm each side (0.96": 21.7 x 10.9, 1.3": 29.4 x 14.7)
win_l = SCREEN == "1.3" ? 31.5 : 24;   // along the case length
win_w = SCREEN == "1.3" ? 17   : 13;   // across the case
win_from_usb = 22;   // board's USB edge -> centre of the lit area     VERIFY
win_y_off = 0;       // + moves the window sideways                   VERIFY

// ---- case ----
tol = 1.0; wall = 2.4; floor_t = 2.0; r = 5;   // r = corner radius
cable_gap = 6;    // extra room at the top end (opposite USB) for wires
lid_t = 2.5; lip_h = 3.0; fit = 0.35; slot_w = 2.8;
// antenna fin on the top end: stick the PCB antenna (about 40 x 10) on it
fin_l = 42; fin_w = 12; fin_t = 3.5; ufl_d = 6;

// ---- derived ----
in_l = board_l + 2*tol + cable_gap; in_w = board_w + 2*tol;
rail_h = pin_drop + 0.5;
pcb_z  = floor_t + rail_h + spacer_t;
in_h   = rail_h + spacer_t + pcb_t + stack_h + 1;
L = in_l + 2*wall; W = in_w + 2*wall; H = floor_t + in_h;
bx = wall + tol; by = wall + tol; bcy = by + board_w/2;
fin_y = W - wall - 2 - fin_w;          // fin toward one side, like a radio

module rrect(l, w, h, rr) {            // rounded-corner box
  hull() for (x = [rr, l - rr], y = [rr, w - rr]) translate([x, y, 0]) cylinder(r = rr, h = h, $fn = 40);
}
module body() {                        // rounded body with a 1.5 mm chamfered back edge
  hull() { translate([1.5, 1.5, 0]) rrect(L - 3, W - 3, 0.01, r - 1.5);
           translate([0, 0, 1.5]) rrect(L, W, H - 1.5, r); }
}
module chevrons(y0, dir) {             // grip grooves on a long side
  for (x = [14 : 7 : L - 14]) for (s = [-1, 1])
    translate([x, y0, H/2]) rotate([0, s*35, 0])
      translate([-0.6, dir > 0 ? -0.01 : -0.8, s > 0 ? 0 : -(H/2 - 5)]) cube([1.2, 0.81, H/2 - 5]);
}

module base() {
  difference() {
    union() {
      difference() { body(); translate([wall, wall, floor_t]) cube([in_l, in_w, in_h + 1]); }
      for (s = [-1, 1])               // rails the header pins plug into
        translate([bx + (board_l - pin_span)/2 - 1, bcy + s*row_pitch/2 - 3, floor_t - 0.01])
          cube([pin_span + 2, 6, rail_h]);
      // antenna fin (prints flat on the bed; antenna sticker goes on its top face)
      translate([L - 1, fin_y, 0]) hull() {
        cube([1, fin_w, fin_t + 4]);                       // root, blended into the wall
        translate([fin_l - 2, 2, 0]) cylinder(r = 2, h = fin_t, $fn = 24);
        translate([fin_l - 2, fin_w - 2, 0]) cylinder(r = 2, h = fin_t, $fn = 24);
        translate([6, 0, 0]) cube([1, fin_w, fin_t]);
      }
    }
    for (s = [-1, 1])                 // pin slots
      translate([bx + (board_l - pin_span)/2, bcy + s*row_pitch/2 - slot_w/2, floor_t])
        cube([pin_span, slot_w, rail_h + 1]);
    // USB-C opening with an outside chamfer
    translate([0, bcy, pcb_z + pcb_t + usb_z]) rotate([0, 90, 0])
      hull() { translate([0, 0, -1]) cube([usb_h + 3, usb_w + 3, 0.01], center = true);
               translate([0, 0, wall + 1]) cube([usb_h + 3, usb_w + 3, 0.01], center = true);
               translate([0, 0, -0.5]) cube([usb_h + 5, usb_w + 5, 0.01], center = true); }
    // u.FL cable hole through the top end wall, just above the fin
    translate([L - wall - 1, fin_y + fin_w/2, fin_t + 4 + ufl_d/2 + 1])
      rotate([0, 90, 0]) cylinder(d = ufl_d, h = wall + 3, $fn = 32);
    chevrons(0, 1); chevrons(W - 0.8, -1);
  }
}

module lid() {   // printed screen side down, lip up
  difference() {
    union() {
      rrect(L, W, lid_t, r);
      translate([wall + fit, wall + fit, lid_t - 0.01]) difference() {
        cube([in_l - 2*fit, in_w - 2*fit, lip_h]);
        translate([1.2, 1.2, -1]) cube([in_l - 2*fit - 2.4, in_w - 2*fit - 2.4, lip_h + 2]);
      }
    }
    // screen window, 45 degree chamfer on the outside face
    translate([bx + win_from_usb, bcy + win_y_off, 0]) hull() {
      translate([0, 0, lid_t + lip_h + 1]) cube([win_l, win_w, 0.01], center = true);
      translate([0, 0, 1.2]) cube([win_l, win_w, 0.01], center = true);
      translate([0, 0, -0.01]) cube([win_l + 2.4, win_w + 2.4, 0.02], center = true);
    }
    // engraved frame line around the screen and the name (outside face)
    translate([bx + win_from_usb, bcy + win_y_off, -0.01]) difference() {
      cube([win_l + 9, win_w + 9, 1.2], center = true);
      cube([win_l + 7.4, win_w + 7.4, 3], center = true);
    }
    translate([bx + win_from_usb + win_l/2 + 13, bcy, -0.01]) mirror([1, 0, 0]) rotate([0, 0, 90])
      linear_extrude(0.7) text("AfetNet", size = 5, halign = "center", valign = "center", font = "Liberation Sans:style=Bold");
  }
}

if (PART == "base" || PART == "both") base();
if (PART == "lid"  || PART == "both") translate([0, W + 10, 0]) lid();
