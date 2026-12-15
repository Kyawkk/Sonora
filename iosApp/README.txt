Sonora for iOS

1. brew install xcodegen
2. cd iosApp && xcodegen generate      (creates Sonora.xcodeproj)
3. open Sonora.xcodeproj, pick your Team under Signing, choose a simulator and press Run.

The first build runs Gradle to compile the shared Kotlin code, so it takes a few minutes.
