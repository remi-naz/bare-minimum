# Clock – iOS build

Data is stored on the device (WebView localStorage). No server needed.

## Requirements
- Mac with Xcode 15+
- Node.js 18+
- Free Apple ID (7-day install) or Apple Developer account

## Build & install
```
cd ios-app
npm install
npx cap add ios
npx cap sync ios
npx cap open ios
```
In Xcode:
1. Select the App target → Signing & Capabilities → choose your Team (Apple ID).
2. Connect your iPhone, select it as the run target, press Run.
3. On the iPhone: Settings → General → VPN & Device Management → trust your developer profile.

App icon: replace the AppIcon set in Xcode with www/app-icon.png (1024×1024 recommended).
