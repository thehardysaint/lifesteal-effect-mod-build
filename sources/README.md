# Release source archives

One zip per release, named `lifesteal-effect-<version>-source.zip`. Each contains the exact
source tree of the tagged commit (`git archive`, prefixed with `lifesteal-effect-<version>/`),
so a release can always be rebuilt from what is stored here — even if the tag is ever moved or
the repository is migrated.

These are mirrors, not the build input: `release.yml` re-archives the tagged tree and attaches
that copy, warning if it differs from the file here.

Regenerate one with:

```bash
./scripts/package-source.sh <version>     # writes sources/lifesteal-effect-<version>-source.zip
```

The folder is marked `export-ignore` in `.gitattributes`, so older zips never end up inside
newer archives.
