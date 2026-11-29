# Build

The build requires [uv](https://docs.astral.sh/uv/) (Python package manager) to
generate the `.lang` translation files that are packaged into the plugin jar.
Install it once, then run `uv sync` in the project root to install the required
Python dependencies:

```bash
curl -LsSf https://astral.sh/uv/install.sh | sh
uv sync
```

Then build the plugin:

```bash
% ./gradlew clean build
```

# Deploy and publish

Creating and publishing a GitHub release requires a GitHub access token in the
environment variable `GITHUB_ACCESS_TOKEN`. Copy `.env-example` to `.env`, fill in
the token (see `.env-example` for the required permissions):

```bash
$ cp .env-example .env       # once; then edit .env
```

With [direnv](https://direnv.net/), `.envrc` loads `.env` automatically when you
enter the project directory (run `direnv allow` once). Without direnv, load it
manually:

```bash
$ set -a; source ./.env; set +a
```

1. Create a new entry at the top of `releases.yml`. Example:
```yml
    releases:
        # mandatory: choose a new release label
      - label: v0.0.20
        # mandatory: the lowest josm version this plugin release is compatible with
        minJosmVersion: 12345
        # optional: a release description. You may refer to github issues.
        description: fixes issue #14
```

1. Create the GitHub release for the current release label
```bash
$ ./gradlew createGithubRelease
```

1. Build the plugin
```bash
$ ./gradlew clean build
```

1. Publish the plugin to the Github releases

The plugin is published to the release for the current release label.

```bash
$ ./gradlew publishToGithubRelease
```
Make sure the release exists and the `contourmerge.jar` is available for this
release: [https://github.com/Gubaer/josm-contourmerge-plugin/releases]

No update of the JOSM wiki is necessary. The entry for the plugin in
[https://josm.openstreetmap.de/wiki/PluginsSource] links to the `contourmerge.jar`
of the latest GitHub release:

```
https://github.com/Gubaer/josm-contourmerge-plugin/releases/latest/download/contourmerge.jar
```

# Update the i18n resources

Translatable strings are uploaded to [Transifex](https://www.transifex.com)
(project `josm`, resource `josm-plugin_contourmerge`). Translations are downloaded
from Transifex and committed to the repository under `src/main/po/<lang>.po`.

## One-time setup

1. Install the Transifex CLI. This installs the `tx` binary into the current
   directory (it is gitignored) and adds it to your `PATH` via `~/.bashrc`:
```bash
curl -o- https://raw.githubusercontent.com/transifex/cli/master/install.sh | bash
source ~/.bashrc
```

1. Install the gettext tools. `xgettext` extracts the translatable strings from
   the Java source files:
```bash
sudo apt install gettext
```

1. Create an API token on Transifex: https://app.transifex.com/user/settings/api/
   and add it as `TX_TOKEN` to the `.env` file (gitignored; copy it from
   `.env-example`). direnv loads it automatically; without direnv, load it
   manually before running `tx` (see [Deploy and publish](#deploy-and-publish)).

## Extract the translatable strings

Scan the Java source files and write the PO template to
`build/i18n/josm-plugin_contourmerge.pot`. The template also includes the plugin
description from `gradle.properties`:

```bash
$ ./gradlew generatePot
```

## Upload the strings to Transifex

Push the generated template so translators can work on it:

```bash
$ tx push --source
```

## Download the translations

Download all languages with at least 20% of the strings translated:

```bash
$ tx pull --all --force --minimum-perc=20
```

To download a single language (e.g. German):

```bash
$ tx pull -l de
```

Translations are written to `src/main/po/<lang>.po`. Commit the updated files:

```bash
$ git add src/main/po
$ git commit
```

## How translations get into the plugin

When the plugin jar is built, the Gradle task `generateLangFiles` converts the
`.po` files in `src/main/po/` into JOSM's binary `.lang` format using
`scripts/po_to_lang.py`. The generated files, one `en.lang` (base language) and
one `<lang>.lang` per translation, are written to `build/i18n/data/` and packaged
into `contourmerge.jar` under `data/`. JOSM loads them at startup.

The Gradle task `extractPluginDescriptions` collects the translated plugin
descriptions. They are added to the jar manifest as `<lang>_Plugin-Description`
attributes, which the JOSM plugin manager displays.

Both tasks are skipped if there are no `.po` files in `src/main/po/`.
