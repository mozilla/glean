# Substituting `glean_parser`

By default the Glean Kotlin SDK requires an exact version of the [`glean_parser`].
It's automatically installed as part of the Glean Gradle Plugin.

For upgrading the required `glean_parser` see [Upgrading glean_parser](../upgrading-glean-parser.md).

For local development the `glean_parser` can be replaced with a development version.
To use `glean_parser` from a git repository, add this to the project's `build.gradle`:

```groovy
ext.gleanParserOverride = "git+ssh://git@github.com/mozilla/glean_parser@main#glean-parser"
```

Adjust the repository URL as needed. `main` can be any available branch.
Ensure the suffix `#glean_parser` exists, as it tells the Python package management about the name.

[`glean_parser`]: https://github.com/mozilla/glean_parser/

## Using an existing Python virtual environment

The Python virtual environment in which `glean_parser` is executed is usually created automatically.
You can override this to use a local `glean_parser` version using the `GLEAN_PYTHON_VENV_DIR` environment variable.

For example the following commands create a new venv,
install `glean_parser`,
then build the Kotlin code.

```
uv venv --seed .venv
.venv/bin/pip install glean_parser
GLEAN_PYTHON_VENV_DIR=$(pwd)/.venv make build-kotlin
```
