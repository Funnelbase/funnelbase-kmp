// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "KotlinMultiplatformLinkedPackage",
  platforms: [
    .iOS("16.0")
  ],
  products: [
    .library(
      name: "KotlinMultiplatformLinkedPackage",
      type: .none,
      targets: ["KotlinMultiplatformLinkedPackage"]
    )
  ],
  dependencies: [
    .package(path: "subpackages/_demo_shared"),
    .package(path: "subpackages/_funnelbase-kmp"),
    .package(path: "subpackages/com_funnel_base_funnelbase_kmp_0_1_0")
  ],
  targets: [
    .target(
      name: "KotlinMultiplatformLinkedPackage",
      dependencies: [
        .product(name: "_demo_shared", package: "_demo_shared"),
        .product(name: "_funnelbase-kmp", package: "_funnelbase-kmp"),
        .product(name: "com_funnel_base_funnelbase_kmp_0_1_0", package: "com_funnel_base_funnelbase_kmp_0_1_0")
      ]
    )
  ]
)
