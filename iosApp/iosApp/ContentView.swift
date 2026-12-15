import SwiftUI
import AVFoundation
import SonoraUI

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        // Let music keep playing with the screen locked or in the background.
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .default)
        try? AVAudioSession.sharedInstance().setActive(true)
        return MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .onOpenURL { url in
                _ = MainViewControllerKt.handleIncomingUrl(url: url.absoluteString)
            }
    }
}
