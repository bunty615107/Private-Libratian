# CI Workflow Update — Manual Step Required
GitHub App token lacks `workflows` permission, so `.github/workflows/build.yml` could not be pushed via git.
The intended production-ready workflow (validated locally) is in `TEST_REPORT.md` § CI / Delivery and includes:
- concurrency cancel-in-progress
- timeout 45m
- android-actions/setup-android@v3
- precise targets: testDebugUnitTest, lintDebug, assembleDebug/Release with --stacktrace
- artifact if-no-files-found:ignore + lint upload on failure

Apply manually with a PAT or via GitHub UI:
```bash
# From local with new workflow staged:
git checkout arena/019faa4d-private-libratian
# (re-apply changes from TEST_REPORT description)
# then push with PAT that has workflows:write
```
