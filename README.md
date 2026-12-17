<img src="src/main/resources/assets/mending_info/icon.png" width="80" align="right" alt="Diamond chestplate and XP bottle">

# Disproven's Mend IQ

See how to split the XP bottles you have left between your armor pieces. Mend IQ updates the count for each piece as you repair it, so you can smart mend without reopening your inventory to check durability.

## Downloads

Choose your Minecraft version to download **Mend IQ 1.6.0** for Fabric. You only need one JAR.

- **[Download for Minecraft 1.21.11](https://raw.githubusercontent.com/disprovengit/mend-iq/main/downloads/mend-iq-1.6.0%2B1.21.11.jar)**
- **[Download for Minecraft 26.1.x](https://raw.githubusercontent.com/disprovengit/mend-iq/main/downloads/mend-iq-1.6.0%2B26.1.jar)**
- **[Download for Minecraft 26.2](https://raw.githubusercontent.com/disprovengit/mend-iq/main/downloads/mend-iq-1.6.0%2B26.2.jar)**
- **[Download for Minecraft 26.3](https://raw.githubusercontent.com/disprovengit/mend-iq/main/downloads/mend-iq-1.6.0%2B26.3.jar)**

Place the JAR and the matching version of Fabric API in your Fabric instance’s `mods` folder. Mend IQ runs on the client. Mod Menu is optional and lets you customize the display.

Upgrading from Mending Info? Replace the old JAR with Mend IQ. The Fabric ID and `config/mending-info.json` stay the same so your settings carry over.

## Turn Mend IQ on or off

Open **Mod Menu → Mend IQ → Settings** and click **Mend IQ: On** at the top. Switching it off hides the HUD, inventory estimates and armor highlights, and stops bottle calculations. Click **Done** to save. Turning it back on restores your display preferences.

For an optional keyboard shortcut, click **Key: Unbound** beside the switch, press an unused key, then click **Done**. Press the key in a world to toggle Mend IQ once per press. It stays inactive in menus and chat. To clear the shortcut, click the key button and press **Esc**. Click elsewhere to cancel a change.

## What's new in 1.6.0

- **Move HUD** lets you drag the whole display or nudge it with the arrow keys. Click **Done** to save or press **Esc** to cancel. **Reset position** restores automatic placement beside the hotbar.
- **Armor order** lets you click two pieces to swap them, reverse the row, or reset to boots first. Durability, highlights and bottle counts follow each piece. Inventory slots and repair priorities stay the same.
- Settings are grouped into **Armor HUD**, **XP bottles**, and **Colors & highlights**, with live previews alongside them.

Your existing settings carry over. To move the display, turn on at least one of **Armor HUD** or **HUD bottles**.

## Reading the HUD

By default, the four slots show your boots, leggings, chestplate, and helmet. Exact durability appears above each slot, below its bottle estimate. You can show percentages or just the bars. **HUD scale** offers Minecraft's numbered GUI sizes for the current window. **Auto** follows the game's current GUI size.

A bottle above a piece shows the estimated bottle count for that item. The same estimates appear vertically beside the equipped armor in the inventory. **Armor HUD**, **HUD bottles**, and **Inventory** toggle their displays independently. **HUD bottle scale** and **Inv. bottle scale** use numbered Minecraft GUI sizes. Each bottle's **Auto** option matches the surrounding slots. Counts overlap the bottom-right corner of each bottle by default. Turn off **Stack counts** for side-by-side labels. **Bottle glint** controls the enchantment shimmer on the estimates.

Each estimate assumes an average of 7 XP per bottle and 2 durability per XP. Actual repairs vary. To target one piece, take off the other damaged Mending armor and put away damaged Mending items in either hand.

Estimates use the highest shared remaining durability that every piece in the repair plan can reach. A piece's bottle estimate disappears when it reaches or exceeds that target.

## Customization

The settings screen previews the HUD and inventory with sample armor, even from the title screen. **Durability colors** previews valid edits before you save them.

**Color: Durability** is the default for new installs and upgrades from 1.4. Each number and its slot tint use the same vanilla durability gradient or your custom percentage bands. A piece near full durability stays green even when it needs the most bottles.

**Color: XP priority** optionally colors the numbers and slots by estimated bottle count. The four ranks default to red, orange, yellow and lime, with green for zero bottles under your current budget. Ties share a color. Edit all five in **XP colors** using six-digit hex values. Saving either palette selects its color mode.

**HUD tint** and **Inv. tint** control the slot backgrounds independently. **Zero XP** hides or shows the zero-bottle tint in both views. **Opacity** adjusts both tints from 0% to 100% and defaults to 29%. These controls leave number colors active. Inventory tints follow armor you take off into your backpack, hotbar, or offhand.

## How bottles are allocated

The estimates share the bottles in your hotbar, backpack, and offhand. For each bottle, the plan treats pieces within 3 durability points of the lowest eligible piece as tied. Ties go to the chestplate first, then leggings, boots, and helmet. The plan compares projected durability again after each bottle. For example, with boots at 321, leggings at 336, a chestplate at 333 and a helmet at 320, the first bottle goes to the boots and the second to the helmet.

Recently equipped pieces moved into your carried inventory stay in the plan while you target one piece. The estimate updates as the game reports changes to your durability and bottle supply.

## Building and testing

For Minecraft 1.21.11, use JDK 21 and run `./gradlew build` on macOS or Linux, or `.\gradlew.bat build` on Windows. The remapped Fabric JAR is in `build/libs`. To run the optional client tests, use `./gradlew -PclientQa runClientGameTest` with a graphical desktop. Game audio is disabled during the tests.

For 26.x, use PowerShell 7 on Windows with JDK 25 on PATH. Run `./scripts/build-port.ps1 -Version 26.3` with the desired version (26.1, 26.2 or 26.3). The 26.1 build targets 26.1.2. The ports share [Java source](ports/shared/src/main/java/dev/mendinginfo) and use a small version-specific screen adapter. The offline script expects the corresponding game and libraries in the Minecraft launcher cache and the dependencies listed in the script in the Gradle cache. Fabric API can also be placed directly in `build/ports/` under its original filename. The tested API builds are 0.155.5+26.1.2, 0.158.0+26.2 and 0.163.0+26.3.

The repair math is in [MendingPlan.java](src/main/java/dev/mendinginfo/MendingPlan.java). [MendingLoadout.java](src/main/java/dev/mendinginfo/MendingLoadout.java) tracks armor when you unequip it.

## Checking downloads

Compare the SHA-256 of your download with the entry in [SHA256SUMS](SHA256SUMS). On Windows, run `Get-FileHash .\mend-iq-1.6.0+1.21.11.jar` in PowerShell. Independently built JARs may differ in archive metadata.

The mod is available under the [MIT License](LICENSE). The Gradle wrapper retains its upstream license.
