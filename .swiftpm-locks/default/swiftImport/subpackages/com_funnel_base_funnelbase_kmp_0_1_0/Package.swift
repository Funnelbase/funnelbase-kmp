// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "com_funnel_base_funnelbase_kmp_0_1_0",
  platforms: [
    .iOS("16.0")
  ],
  products: [
    .library(
      name: "com_funnel_base_funnelbase_kmp_0_1_0",
      type: .none,
      targets: ["com_funnel_base_funnelbase_kmp_0_1_0"]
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
      name: "com_funnel_base_funnelbase_kmp_0_1_0",
      dependencies: [
        .product(
          name: "FunnelbaseObjC",
          package: "funnelbase-ios"
        )
      ]
    )
  ]
)
