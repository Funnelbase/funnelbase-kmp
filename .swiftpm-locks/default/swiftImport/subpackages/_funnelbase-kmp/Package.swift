// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "_funnelbase-kmp",
  platforms: [
    .iOS("16.0")
  ],
  products: [
    .library(
      name: "_funnelbase-kmp",
      type: .none,
      targets: ["_funnelbase-kmp"]
    )
  ],
  dependencies: [
    .package(
      url: "https://github.com/Funnelbase/funnelbase-ios.git",
      exact: "0.4.0"
    )
  ],
  targets: [
    .target(
      name: "_funnelbase-kmp",
      dependencies: [
        .product(
          name: "FunnelbaseObjC",
          package: "funnelbase-ios"
        )
      ]
    )
  ]
)
