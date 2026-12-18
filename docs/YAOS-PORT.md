# YaOS-inspired interface port

This is an implementation guide for the YAerial TV home-screen redesign.
It describes an original interface inspired by the public YaOS navigation model;
it does not copy proprietary artwork, source code, or service endpoints.

## Navigation

Keep a persistent left rail with these destinations:

- Search: local app search first; system text input and optional voice intent when supported.
- Home: featured/recent rows and the user's installed apps.
- TV: available Android TV input/channel data from the device's TV Input Framework.
- Catalog: local media providers only when installed and exposing launchable activities.
- Kids: a curated view of installed apps, respecting the existing Kids and Elders restrictions.
- Music: installed audio apps and local audio sources.
- Apps: all installed launchable applications.

No store, recommended-install cards, APK downloads, or app-install prompts.

## Functional requirements

- D-pad navigation, focus restoration, Back behavior, and touch input.
- Every app card launches the real installed package through the existing launcher path.
- Search filters installed apps and opens the selected result.
- TV screen reads channels/inputs from Android TV APIs where available. If the firmware
  exposes no channel provider, show an honest empty state and a route to the TV's own input
  panel; never fabricate playable channels.
- Catalog, Kids, and Music must not pretend to stream content. They show real local sources
  or a clear unavailable state until a supported provider is integrated.
- Keep existing wallpaper, screensaver, parental controls, control center, and app layout
  persistence working.
- Keep standard and guard flavors behavior identical except their HOME intent filters.

## Visual direction

Use a dark cinematic canvas, large 16:9 content cards, a compact left navigation rail,
clear focus scaling, and restrained transitions. Build with the project's existing
960x540 Compose canvas, Palette, Motion, and Pressable components.

## Implementation order

1. Add navigation state and D-pad accessible left rail.
2. Add Home and Apps views backed by the existing AppEntry list.
3. Add Search backed by installed apps.
4. Add TV view backed by Android TV's available input/channel APIs.
5. Add honest provider-aware Catalog, Kids, and Music views.
6. Run unit tests, standard/guard release builds, and lint. Do not claim TV compatibility
   until tested on the DEXP device.
