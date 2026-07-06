rootProject.name = "JVEngine"

include("engine-core")
include("engine-renderer-vulkan")
include("engine-editor-backend")
include("engine-editor")
include("engine-launcher")
include("engine-runtime")
include("examples-basic-window")
project(":examples-basic-window").projectDir = file("examples/basic-window")
include("examples-example-plugin")
project(":examples-example-plugin").projectDir = file("examples/example-plugin")
