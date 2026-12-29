# Nightfall — Publishing and Monetization Notes

These notes describe how the mod can be distributed and monetized. Nightfall 1.0.0 is published as a GitHub release only; CurseForge and Modrinth pages have not been created.

## 1. Platforms

### CurseForge

- **Author share:** 70% of revenue, 30% to the platform.
- **Reward Program:** authors earn points based on project popularity (downloads through the client and website). Point value: **$0.05**. There is no exact download-to-points rate; the algorithm is internal and changes monthly. An internal popularity threshold must be crossed before points start accruing.
- **Payouts:** PayPal (from $5), bank transfer (US, Europe, Canada, Australia), Amazon gift cards for some countries. Check availability for Kazakhstan in the author dashboard.
- **Requirements:** author account, acceptance of the Reward Program terms, published and active project. The author must sign in at least once every 60 days or points stop accruing.
- **Note:** revenue is seasonal — lower at the start of the year, higher around holidays.

### Modrinth

- **Author share:** 75% of the platform's advertising revenue, 25% to Modrinth.
- **Accrual:** automatic for all uploaded projects based on page views and launcher downloads. No threshold; it starts with the first download.
- **Payouts:** PayPal, Venmo, gift cards. Payments are NET 60: December revenue becomes available around March.
- **Note:** less traffic than CurseForge, but also less competition. A good second platform.

### Direct sales (Patreon, Ko-fi)

- Only worth it once there is an audience. At launch, zero.
- Could be added later: early access to new versions, votes on mechanics.

## 2. Publishing plan

1. License: MIT for the code (already in `LICENSE`).
2. Build the jar: `./gradlew build` → `build/libs/nightfall-1.0.0.jar`.
3. Create a CurseForge project (category Mods → Gameplay/Utility, versions 26.4.1, loader Fabric).
4. Create a Modrinth project (same versions, tags `fabric`, `utility`).
5. Description: 3 paragraphs + feature list + screenshot + short GIF/video.
6. State that the mod is server-side and does not need to be installed on the client.
7. Check that the file passes moderation on both platforms.

## 3. Getting the first downloads

- **Short video** (TikTok/YouTube Shorts): "I made a mod where every night makes mobs stronger" + 15 seconds of gameplay. This is the main traffic channel for new mods.
- **Reddit posts** in r/feedthebeast and r/MinecraftMods (no spam, follow subreddit rules).
- **Discord servers** for modpacks and the Fabric community.
- **Update for new Minecraft versions within 48 hours** after a Mojang release — free traffic from launchers and modpacks.

## 4. What not to do

- Do not buy downloads or use bots — Modrinth permanently bans for this.
- Do not promise features in the description that the mod does not have.
- Do not distribute the mod without sources if the license requires them.
- Do not use third-party assets or code without a license.

## 5. Realistic expectations

- Revenue will be close to zero for the first months. That is normal.
- Growth comes from a portfolio of 2–3 mods and regular updates, not from one mod.
- A $500–3000 MRR goal is about several successful projects and an accumulated audience, not one mod.
- The main risk is abandoning the project after the first version. MVP success criterion: 1000 downloads in the first month.
