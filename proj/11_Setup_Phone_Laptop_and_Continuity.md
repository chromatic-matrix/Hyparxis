# Setting up the phone and laptop, and keeping the work safe

## Where the work lives

- **The apps' source code, mining records and build tools** are in Claude's cloud workspace.
  - The workspace usually survives between chats, but nothing guarantees it.
  - **`Magnum_Complete_Backup_<date>.zip`** is the full copy. It contains:
    - the source of all three apps;
    - the build scripts;
    - every mining record;
    - the catalogue;
    - the handoff and state files;
    - the app signing key (`sign/debug.keystore`).
  - **Keep that zip private.** It holds the signing key and your mining notes.
- **Your books** are your own uploaded zips.
  - The workspace can rebuild its searchable text from them.
  - The text index is not in the backup because it is large.
- **Your journal, readings and tracker progress** live only on the phone, inside each app. Back them up from the apps' Backup buttons; see step 4 of the phone setup.

## Galaxy S24 (do this first)

1. **Make a folder.** In Google Drive, create a folder called `Magnum`, with the subfolders `apks`, `backups` and `source`. Put every new APK and every `Magnum_Complete_Backup` zip in it.
2. **Install the apps.**
   - Open each APK from Drive or My Files. Allow "Install unknown apps" for that app when Android asks.
   - Always install over the existing app. **Never uninstall first**: uninstalling deletes the app's data.
   - If Android ever says "App not installed" or reports a conflict, stop and tell Claude. It means the signing key changed. The key is in the backup zip, so it can be fixed without losing your data.
3. **Set the permissions.**
   - **Astra Operandi:** allow notifications and "Alarms & reminders". Allow location, or set the home place or a manual place in its Settings.
   - **Magus:** allow notifications.
   - **Battery:** Settings → Battery → Background usage limits → add all three apps to *Never sleeping apps*. Then, for each app, go to Apps → the app → Battery → *Unrestricted*. Without this, Samsung delays the hour chimes, the Moon alerts and the widgets.
4. **Back up your data every week.**
   - Astra Operandi and Arcana Magnum: Settings → *Backup and restore* → *Back up now*.
   - Magus: the *Backup* button.
   - Save each zip to Drive → `Magnum/backups`.
   - To move to a new phone, or to recover after an uninstall: install the apps, then use *Restore…*.
5. **Add the widgets.** Long-press the home screen → Widgets. Add the Magus brief, the Astra Moon widget and the Arcana practice widget.
6. **Report problems.** Note anything that crashes or looks wrong, with the screen and what you tapped. Paste it into the next chat; screenshots help.

## Laptop (when you have time)

1. **Make the folders.** Create `Documents/Magnum/` with the subfolders `source`, `library`, `backups` and `apks`.
   - Unzip the latest `Magnum_Complete_Backup` zip into `source`.
   - Put your Books zips into `library`.
2. **Install the tools.**
   - Git.
   - Android Studio, which includes the Android SDK and JDK 17.
   - Python 3.12, then run `pip install pymupdf pandas pillow`.
3. **Make a private GitHub repository** (private, never public) called, for example, `magnum-apps`.
   - Push `source/magnum`, `source/core`, `source/archive/mining` and `source/archive/tools` to it.
   - Add a `.gitignore` that excludes the books, your personal charts, `*.keystore` and `build/`.
   - Store the keystore separately, in an encrypted place such as Drive or a password manager.
   - Once the repository exists, tell Claude its name. Claude can then attach it and commit every session's work there, which is the most reliable protection against loss.
4. **Build on the laptop** by opening `source/magnum` in Android Studio.
   - Copy `sign/debug.keystore` to `C:\Users\<you>\.android\debug.keystore`, replacing the one there. Builds will then install over the apps on your phone.
   - Run the tests: `gradlew :core:testDebugUnitTest`.
   - Build an app: `gradlew :arcana:assembleDebug`.
   - Use Git Bash or WSL for `build_three.sh`. The paths inside it point at the cloud workspace (`/home/claude/...`) and must be edited to your folders.
5. **Use other AI tools** (Antigravity, ChatGPT, Gemini):
   - Open the `magnum` folder in them.
   - `magnum/CLAUDE.md` holds your standing rules (copyright, privacy, Bardon exclusion, honest labelling) and the build facts. Any assistant should read it first.
   - Their changes should come back as Git commits, so nothing silently overwrites the history.

## Not running out of context

Claude's memory of a long chat runs out, but the files don't. The work is designed so that every session can be resumed:

- **`CONTINUATION_HANDOFF.md`** is updated at the end of every slice: what was built, the versions, open problems and the next step.
  - A copy is in this Project as `claude/omni-archive/12_Continuation_Handoff.md`.
  - `STATE.md`, `INTEGRATION_LEDGER.csv` and `MINING_STATE.json` record progress.
- **Each work session:**
  - Start a new chat in this Project.
  - Write: *"Resume from the handoff. Next: <what you want>."*
  - If the cloud workspace has been reset, upload the latest backup zip in that chat.
- **One or two goals per chat** (for example "Tree of Life screen" or "mine Agrippa Book II") gets better results than "do everything". A long chat summarises itself and loses detail.
- **Mining** runs in background readers, one book at a time, and each book is saved as it finishes. A usage limit costs at most the book in progress.
