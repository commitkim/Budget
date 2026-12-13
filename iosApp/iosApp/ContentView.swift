import UIKit
import SwiftUI
import Shared

private final class DisabledEdgeGestureDelegate: NSObject, UIGestureRecognizerDelegate {
    func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
        false
    }
}

final class BudgetHostingController: UIViewController {
    private let composeVC = MainViewControllerKt.MainViewController()
    private let disabledEdgeDelegate = DisabledEdgeGestureDelegate()

    override func viewDidLoad() {
        super.viewDidLoad()
        addChild(composeVC)
        composeVC.view.frame = view.bounds
        composeVC.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(composeVC.view)
        composeVC.didMove(toParent: self)
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        DispatchQueue.main.async { [weak self] in
            guard let self, let root = self.view.window ?? self.view else { return }
            self.disableRightEdgeBackGesture(in: root)
        }
    }

    private func disableRightEdgeBackGesture(in root: UIView) {
        for recognizer in root.gestureRecognizers ?? [] {
            if let edge = recognizer as? UIScreenEdgePanGestureRecognizer,
               edge.edges.contains(.right) {
                edge.edges.remove(.right)
                if edge.edges.isEmpty {
                    edge.isEnabled = false
                    edge.delegate = disabledEdgeDelegate
                }
            }
        }
        for subview in root.subviews {
            disableRightEdgeBackGesture(in: subview)
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        BudgetHostingController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea(.keyboard)
    }
}
