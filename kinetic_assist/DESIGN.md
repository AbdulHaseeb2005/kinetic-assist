---
name: Kinetic Assist
colors:
  surface: '#faf9fb'
  surface-dim: '#dbd9dc'
  surface-bright: '#faf9fb'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f5f3f6'
  surface-container: '#efedf0'
  surface-container-high: '#e9e8ea'
  surface-container-highest: '#e3e2e4'
  on-surface: '#1b1c1e'
  on-surface-variant: '#514532'
  inverse-surface: '#303032'
  inverse-on-surface: '#f2f0f3'
  outline: '#847560'
  outline-variant: '#d6c4ac'
  surface-tint: '#7e5700'
  primary: '#7e5700'
  on-primary: '#ffffff'
  primary-container: '#ffb400'
  on-primary-container: '#6b4900'
  inverse-primary: '#ffba35'
  secondary: '#0054cb'
  on-secondary: '#ffffff'
  secondary-container: '#2d6deb'
  on-secondary-container: '#fefcff'
  tertiary: '#006a6a'
  on-tertiary: '#ffffff'
  tertiary-container: '#5dd4d4'
  on-tertiary-container: '#005959'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#ffdeac'
  primary-fixed-dim: '#ffba35'
  on-primary-fixed: '#281900'
  on-primary-fixed-variant: '#5f4100'
  secondary-fixed: '#dae2ff'
  secondary-fixed-dim: '#b1c5ff'
  on-secondary-fixed: '#001847'
  on-secondary-fixed-variant: '#0040a0'
  tertiary-fixed: '#80f5f4'
  tertiary-fixed-dim: '#61d8d8'
  on-tertiary-fixed: '#002020'
  on-tertiary-fixed-variant: '#004f50'
  background: '#faf9fb'
  on-background: '#1b1c1e'
  surface-variant: '#e3e2e4'
typography:
  display-lg:
    fontFamily: Inter
    fontSize: 40px
    fontWeight: '700'
    lineHeight: 48px
    letterSpacing: -0.02em
  display-md:
    fontFamily: Inter
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.015em
  headline-lg:
    fontFamily: Inter
    fontSize: 26px
    fontWeight: '700'
    lineHeight: 32px
    letterSpacing: -0.01em
  headline-md:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 26px
    letterSpacing: -0.005em
  headline-sm:
    fontFamily: Inter
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 24px
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '400'
    lineHeight: 16px
  label-lg:
    fontFamily: Inter
    fontSize: 15px
    fontWeight: '600'
    lineHeight: 20px
    letterSpacing: 0.01em
  label-md:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '600'
    lineHeight: 16px
    letterSpacing: 0.02em
  label-sm:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '500'
    lineHeight: 14px
    letterSpacing: 0.02em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  gutter-sm: 0.75rem
  margin: 1rem
  margin-lg: 1.5rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
---

## Brand & Style

This design system drives an on-demand roadside assistance mobile experience built natively for modern Android surfaces. Balancing urgent utility with calm operational clarity, the aesthetic draws inspiration from high-throughput mobility leaders like Uber and Careem while honoring Google Material Design 3 guidelines.

### Personality & Emotional Response
- **Decisive & Reassuring:** A stranded driver is often stressed, distracted, or in a vulnerable roadside scenario. The interface minimizes friction, eliminates cognitive load, and surfaces critical actions with immediate legibility.
- **Precision Utility:** Clean structural hierarchy, high-contrast statuses, and purposeful iconography convey tactical reliability and operational speed.
- **Warm & Energetic Accents:** The golden amber primary action anchors high-priority intent, balanced against an authoritative royal blue navigation and system-state baseline.

### Design Movement
- **Modern Mobility (Refined Material 3):** Light, breathable surfaces, high-contrast structural borders, subtle floating elevations, and rounded cards. The tactile feel is physical yet digital-first, tailored for glanceable comprehension in outdoor lighting conditions.

## Colors

The palette establishes an unmistakable hierarchy between mission-critical actions, navigation cues, and dynamic dispatch states.

### Core Color Roles
- **Primary / Critical CTA (`#FFB400` - Warm Amber):** Reserved exclusively for high-priority operational interactions—requesting rescue, confirming pick-up locations, or calling dispatch.
- **Secondary / Interactive Accent (`#2F6FED` - Royal Blue):** Used for interactive links, selected tab items, bottom navigation active states, and informative highlights.
- **Tertiary / En Route & Arrived (`#14A3A3` - Teal):** Designates active provider tracking, vehicle dispatch, and technician arrival.
- **Success / Completed (`#1FA463` - Emerald Green):** Signals completed services, verified payments, and battery test clearance.
- **Destructive / Error (`#E5484D` - Crimson):** Reserved for cancellations, road hazard warnings, and input validation failures.

### Canvas & Surface Hierarchy
- **Main Canvas:** `#FFFFFF` serves as the primary base for main views, cards, and modal dialogs.
- **Secondary Surface:** `#F5F7FA` provides functional contrast for behind-the-sheet map backdrops, input backgrounds, and disabled container states.
- **Border / Divider:** `#E5E7EB` separates stacked lists, form controls, and card perimeters with subtle definition.

### Typography Contrast
- **Primary Text:** `#17181A` achieves high contrast on `#FFFFFF` and `#F5F7FA` surfaces for effortless outdoor daylight visibility.
- **Secondary Text:** `#6B7280` provides supporting context, timestamps, metadata, and placeholder text.

## Typography

Inter serves as the primary typographic engine across all Android surfaces. Its tall x-height, neutral geometric proportions, and robust rendering at small sizes make it ideal for high-density automotive telematics, driver status cards, and real-time mapping dashboards.

### Scale Rules
- **Display & Large Headlines:** Used for critical arrival times ("8 mins"), total cost breakdowns, and high-level incident confirmations.
- **Headlines (MD & SM):** Employed for bottom-sheet titles, provider vehicle names ("Flatbed Towing - Ford F-550"), and service selection titles.
- **Body Hierarchy:** Maintained at `16px` for optimal field legibility during stressful interactions, stepping down to `14px` for detailed subtext and vehicle specs.
- **Labels & Overlines:** Kept medium to semibold with slight tracking for badge notifications, vehicle license plates, status chips, and button labels.

## Layout & Spacing

The layout system is tailored to mobile handheld use, optimized for single-thumb ergonomics and rapid interactions.

### Layout Philosophy & Grid
- **Screen Margins:** Standard Android screen edges utilize a continuous `16px` (`margin`) outer gutter, expanding to `24px` (`margin-lg`) on tablet and landscape orientation.
- **Card-Level Gutters:** Adjacent cards or horizontal vehicle carousels maintain a strict `12px` to `16px` interval.
- **Touch Target Rule:** All interactive touch elements conform strictly to the Android Material 48x48dp minimum physical bounding box, irrespective of visual padding.

### System chrome integration
- **Android Top Status Bar:** Transparent/edge-to-edge overlay with dark system icons (`#17181A`). Accommodates time (9:41), battery, Wi-Fi, and 5G indicators with a reserved height of `44px` on modern Android cutouts.
- **Android Bottom Navigation Bar:** Anchored at the screen base with a fixed `56px` to `64px` height, reserving an additional `16px` to `24px` for the gesture navigation bar pill.

## Elevation & Depth

Visual depth combines Material Design 3 surface containment with ambient, ultra-diffused drop shadows. The goal is clear separation between the underlying map layer, dynamic bottom sheets, and floating system controls.

### Depth Tiers
- **Tier 0 (Map & Canvas):** Flat baseline `#FFFFFF` or interactive map viewport.
- **Tier 1 (Surface Cards & Inputs):** `#FFFFFF` cards resting on `#F5F7FA` surfaces, framed with a 1px solid `#E5E7EB` outline and an ambient shadow: `0 2px 8px rgba(0, 0, 0, 0.04)`.
- **Tier 2 (Floating Action Buttons & Bottom Sheets):** Persistent floating map widgets (re-center, emergency SOS trigger) and expandable bottom sheets leverage `0 4px 16px rgba(0, 0, 0, 0.08)` to clearly separate interaction surfaces from map textures.
- **Tier 3 (Modal Dialogs & Alerts):** Centered emergency confirmation dialogs feature `0 12px 32px rgba(23, 24, 26, 0.16)` alongside a 40% `#17181A` scrim overlay.

## Shapes

The shape vocabulary mirrors contemporary automotive applications: softened, modern, and accessible without entering overly playful territory.

### Corner Radius System
- **Cards & Bottom Sheets (16px / `rounded-lg`):** Main assistance request containers, service option cards, and technician profiles feature a prominent `16px` radius.
- **Form Controls & Inputs (12px / `rounded-md`):** Text fields, location search bars, and dropdown triggers utilize a crisp `12px` radius.
- **Buttons (12px to 16px):** Primary actions use a soft `14px-16px` corner radius or a pill-shape for floating contextual tags.
- **Status Badges & Chips (Pill / 9999px):** Status indicators ("Arrived", "Completed", "En Route") adopt a full capsule shape for immediate distinction against structured rectangular cards.

## Components

### Buttons
- **Primary Action (Call Dispatch / Request Assist):** Height: `52px` minimum. Background: `#FFB400` (Warm Amber). Text: `#17181A` (Bold Inter 15px). Radius: `14px`. Subtle drop shadow: `0 4px 12px rgba(255, 180, 0, 0.28)`.
- **Secondary Action (Cancel / Edit Details):** Height: `48px`. Background: `#F5F7FA`. Text: `#17181A`. Border: `1px solid #E5E7EB`.
- **Destructive Button (SOS / Emergency Abort):** Background: `#E5484D`. Text: `#FFFFFF`.

### Cards & Service Tiles
- **Selection Card:** `#FFFFFF` background, `16px` radius, `1px solid #E5E7EB` border.
- **Selected State:** Border switches to `2px solid #2F6FED` with a subtle tint layer (`#2F6FED` at 4% opacity).
- **Technician Tracking Card:** Houses provider avatar, license plate tag (`#F5F7FA` pill with monospace/bold tracking), ETA headline, and direct call button.

### Input Fields
- **Search & Incident Description:** Height: `50px`. Fill: `#F5F7FA`. Border: `1px solid #E5E7EB`. Corner radius: `12px`. Placeholder text: `#6B7280`. Active focused state: `#FFFFFF` fill with `2px solid #2F6FED` ring.

### Status Chips & Badges
- **Arrived Chip:** `#14A3A3` text on `#14A3A3` at 12% tint background. Rounded pill shape, `8px` vertical padding, `14px` horizontal padding.
- **Completed Chip:** `#1FA463` text on `#1FA463` at 12% tint background.
- **Critical / Hazard Chip:** `#E5484D` text on `#E5484D` at 12% tint background.

### Navigation Chrome
- **Android Status Bar:** Positioned at top, height `44px`, transparent background, content rendered in `#17181A`.
- **Bottom Navigation Bar:** Height `64px` + bottom safe area. Surface: `#FFFFFF` with `1px solid #E5E7EB` top border. Active icons/labels in `#2F6FED`, inactive in `#6B7280`. Includes a floating `#FFB400` emergency help trigger where applicable.