# Third-Party Notices

GTNH AE2 Advanced Categories is licensed under LGPL-3.0-only. These notices identify
the development-time dependencies used to compile and test the mod. The source
repository intentionally does not redistribute their JAR files; obtain them from
their upstream projects and follow their licenses.

| Component | Version used for verification | License | Upstream |
|---|---|---|---|
| Applied Energistics 2 (GTNH Unofficial) | rv3-beta-1104-GTNH | LGPL-3.0-only | https://github.com/GTNewHorizons/Applied-Energistics-2-Unofficial |
| NotEnoughItems (GTNH) | 2.8.175-GTNH | LGPL-3.0 | https://github.com/GTNewHorizons/NotEnoughItems |
| GTNH Lib | 0.11.58 | LGPL-3.0 | https://github.com/GTNewHorizons/GTNHLib |
| fastutil | 8.5.12 | Apache-2.0 | https://github.com/vigna/fastutil |
| Gson | 2.2.4 | Apache-2.0 | https://github.com/google/gson |
| Gradle Wrapper | 9.9.0 | Apache-2.0 | https://github.com/gradle/gradle |

The versions above describe the local build environment. Except for the
standard Gradle Wrapper JAR (`gradle/wrapper/gradle-wrapper.jar`, required by
the committed build wrapper), they are not bundled in the published mod JAR and
are not committed to the GitHub source tree.

The mod uses reflective/client API access to GTNH, AE2, NEI and Thaumcraft for
optional integration. No third-party mod source files or textures were copied
into this project. Recipe short-name labels in
`assets/aecategories/gt-recipe-names.json` are project data maintained with the
project author and do not contain copied third-party assets.

Thaumcraft is an optional runtime dependency for essentia icons and essentia
category viewing; no Thaumcraft code or textures are redistributed here.

If a dependency is later redistributed, verify its upstream license and include
the corresponding notices and license text before publishing.
