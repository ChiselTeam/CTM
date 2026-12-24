# CTM (Connected Texture Mod)

CTM is a NeoForge library that provides advanced connected texture rendering for Minecraft blocks. It allows modders to easily implement various connection patterns and visual effects using a simple JSON-based model system and a fluent Data Generation API.

## Features

- **Multiple Connection Types**:
    - **Standard**: The classic 47-state connection pattern.
    - **TBS (Top-Bottom-Side)**: Specialized connections for blocks with distinct top/bottom faces.
    - **Directional (Horizontal/Vertical)**: Connections that follow a specific axis.
    - **Multiblock (2x2, 3x3, 4x4)**: Fixed or dynamic tiling patterns.
    - **Anti-Repeat (AR)**: Random rotation/tiling to break up repetitive patterns.
- **Eldritch Effect**: Dynamic UV-perturbation for mystical or shifting textures.
- **Fluent DataGen API**: Easily generate complex CTM model files.
- **NeoForge Native**: Built from the ground up for NeoForge 26.1.2.

## Experimental texture compatibility

CTM offers two independent client options for Minecraft 26.1.2. Animation streaming keeps one GPU texture per selected non-interpolated sprite, or two for interpolation. Static batching limits how many temporary static sprite textures are staged together during an atlas upload. Both default to off.

After starting the client once, edit `config/ctm-client.toml` in the instance directory. These are the defaults:

```toml
[textureCompat]
streamAnimationFrames = false
streamNamespaces = []
streamSprites = []
staticAtlasBatchSize = 0
logTextureMetrics = false
```

To try streaming, enable `streamAnimationFrames` and add a namespace such as `example_mod` to `streamNamespaces` or a sprite ID such as `example_mod:block/clock` to `streamSprites`. Addon registration requests also make sprites eligible when the switch is enabled. To try batching separately, set `staticAtlasBatchSize` to a value from `1` to `4096`. `128` is a starting point for reproducing the original probe settings. `0` uses the stock static upload.

Restart the client or use **F3+T** to apply changes. To roll back, set `streamAnimationFrames` to `false` and `staticAtlasBatchSize` to `0`, then reload. `logTextureMetrics` adds per-atlas counts, estimated frame texture bytes, and upload timings to the client log. These counts describe live texture objects and estimated pixel storage. Driver memory usage can differ.

Addons can call `CTMAnimationStreaming.registerSprite(Identifier)` or `registerNamespace(String)` from NeoForge's `FMLClientSetupEvent`. That event completes before the initial resource reload on the supported 26.1.2 runtimes. Later registrations take effect on the next full reload.

The atlas hooks target the Minecraft 26.1.2 renderer. They have been exercised on NeoForge 26.1.2.116 and 26.1.2.130. The mitigation remains experimental while the affected Intel setup is tested.

## Installation

To use CTM in your development environment, add the following to your `build.gradle`:

```gradle
repositories {
    exclusiveContent {
        forRepository {
            maven {
                name = "Modrinth"
                url = "https://api.modrinth.com/maven"
            }
        }
        filter {
            includeGroup "maven.modrinth"
        }
    }
}

dependencies {
    compileOnly("maven.modrinth:ctmlib:${ctm_version}")
}
```

## Documentation

For detailed information on how to use the library, see the following guides:

- [**Data Generation Guide**](docs/DATAGEN.md) - Learn how to use the fluent API to generate models.
- [**Model JSON Format**](docs/MODELS.md) - Detailed specification of the CTM model JSON format.

## Basic Usage

CTM models are defined in your blockstate JSON files using the `ctm:connected_texture_model` loader.

Example blockstate snippet:
```json
{
  "loader": "ctm:connected_texture_model",
  "model_location": "my_mod:block/my_block",
  "variant": {
    "block": "my_mod:my_block",
    "kind": "standard"
  }
}
```

## License

This project is licensed under the **GPL-3.0** license.
