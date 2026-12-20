# GitHub Uploader V3.1

Android 8+; GitHub Actions builds the debug APK with Java 17 and Gradle 8.9.
Upload ZIPs or selected folders to a repository, preserving hidden workflow files.

## What's fixed
- Empty repositories: preview first, then initialise the default branch by committing one actual project file with the Contents API. Upload the other files in a second commit. An initial README is preferred if it is part of the ZIP. If initialisation succeeds but the second stage fails, retry; smart merge skips unchanged files.
- Existing repositories: merge against the latest default branch, skipping unchanged files and never force-pushing or deleting existing unrelated files.
- Create private (default) or public repositories with an initial README.
- Clearer permissions, conflict, and progress messages.
- ZIP wrapper detection is restricted to recognisable project roots.

## Token permissions
Contents: read/write; Workflows: read/write (for workflow files); Actions: read (build status); Metadata: read. For optional repository creation, Administration: read/write and access to the intended account/repositories are also required. Use minimum access necessary; never publish your token. Encrypted local token storage is retained from V2.

## Install
Upload the ZIP contents to the existing github-uploader repository with the current app or your usual GitHub method, then download the APK artifact from Actions. If using V1/V2 to upload to an empty repository, initialise it manually first as those versions do not contain this fix.

Package name remains com.mike.githubuploader; versionCode 4. The original debug signing workflow remains unchanged. APK upgrades require the exact same signing certificate; hosted debug keys may vary across runs. Do not uninstall unless you're prepared to lose local settings/history. Source package only; live GitHub and device testing are pending.

Limits: 20 MB/file, 80 MB/project, 5000 files. Existing build artifacts and common key files are skipped; review project for secrets yourself. No force push. Builds page lists status and links to browser Actions/artifact downloads.

## V3.1 repository picker fix
Replaces the spinner with a full-width Choose repository button and a searchable list of repositories. Refresh is available both on the upload screen and in the list. The selected repository is saved; loading the list no longer silently changes the destination. If the list is empty, the button loads repositories first. A manual owner/repository field remains available.
