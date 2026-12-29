# Nightfall — техническая архитектура

## 1. Стек

| Компонент | Версия | Примечание |
|---|---|---|
| Minecraft Java | 26.4.1 | совместимость `~26.4` |
| Fabric Loader | 0.20.1 | |
| Fabric API | 0.169.x+26.4.x | первый билд под 26.4.1 вышел в день релиза |
| Java | 25 | и компиляция мода, и Gradle JVM |
| Gradle | 9.8.0 | wrapper в репозитории |
| Fabric Loom | 1.19 | `net.fabricmc.fabric-loom` |
| Маппинги | не нужны | с 26.1 jar не обфусцирован, Mojang-имена |

`gradle.properties`:

```properties
minecraft_version=26.4
loader_version=0.20.1
loom_version=1.19-SNAPSHOT
fabric_api_version=0.169.3+26.4
```

`fabric.mod.json` (зависимости):

```json
"depends": {
  "fabricloader": ">=0.20.1",
  "minecraft": "~26.4",
  "java": ">=25",
  "fabric-api": "*"
}
```

`~26.4` — разрешает 26.4 и хотфиксы (26.4.1), но не 26.5. Это то, что нужно: мод работает на 26.4.1 без пересборки.

## 2. Структура проекта

```
nightfall/
├── build.gradle
├── gradle.properties
├── settings.gradle
├── gradlew
├── src/main/
│   ├── java/dev/fall1ar/nightfall/
│   │   ├── NightfallMod.java              // точка входа (ModInitializer)
│   │   ├── NightfallState.java            // SavedData мира: ночь, флаг кровавой
│   │   ├── NightfallConfig.java           // загрузка/сохранение JSON-конфига
│   │   ├── DifficultyCurve.java           // чистые формулы бонусов
│   │   ├── MobSpawnHandler.java           // применение бонусов при спавне
│   │   ├── NightEventHandler.java         // рассвет/закат, инкремент ночи
│   │   ├── BloodMoonHandler.java          // кровавые ночи (v0.2+)
│   │   ├── EliteMobHandler.java           // элитные мобы (v0.2+)
│   │   └── command/
│   │       └── NightCommands.java         // /nightinfo, /nightreset, /nightset
│   └── resources/
│       ├── fabric.mod.json
│       └── nightfall.mixins.json          // (если понадобятся миксины)
└── docs/
```

## 3. Ключевые классы

### NightfallState

Наследник `SavedData`, хранится в `overworld` (или в `server.overworld().getDataStorage()`).

```java
public class NightfallState extends SavedData {
    private int night = 0;
    private boolean bloodMoonActive = false;
    private long lastProcessedDay = -1L;

    public static NightfallState get(MinecraftServer server) { ... }
    public int getNight() { ... }
    public void incrementNight() { ... }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) { ... }

    public static NightfallState load(CompoundTag tag, HolderLookup.Provider registries) { ... }
}
```

Примечание: в 26.x API `SavedData` работает с `CompoundTag` и `HolderLookup.Provider` — точные сигнатуры проверить по исходникам Fabric API/Yarn-less mappings на момент старта.

### DifficultyCurve

Чистые функции без зависимостей от Minecraft — легко тестировать юнит-тестами.

```java
public final class DifficultyCurve {
    public static double hpBonus(int night, NightfallConfig cfg) {
        return Math.min(night * cfg.hpPerNight, cfg.hpCap);
    }
    public static double damageBonus(int night, NightfallConfig cfg) {
        return Math.min(night * cfg.damagePerNight, cfg.damageCap);
    }
    public static double speedMultiplier(int night, NightfallConfig cfg) {
        return 1.0 + Math.min(night * cfg.speedPerNight, cfg.speedCap);
    }
    public static boolean isEliteNight(int night, NightfallConfig cfg) {
        return cfg.eliteEveryNights > 0 && night > 0 && night % cfg.eliteEveryNights == 0;
    }
    public static boolean isBloodMoonNight(int night, NightfallConfig cfg) {
        return cfg.bloodMoonEveryNights > 0 && night > 0 && night % cfg.bloodMoonEveryNights == 0;
    }
}
```

### NightEventHandler

Слушает события смены дня/ночи. Базовый вариант — `ServerTickEvents.END_SERVER_TICK` с проверкой `level.getDayTime()` и `level.dimension() == Level.OVERWORLD`:

- при переходе из ночи в день (`dayTime % 24000` пересёк 0 или 1000): `state.incrementNight()`, сброс `bloodMoonActive`, сообщение в чат.
- при закате (`dayTime % 24000` пересёк 12000): сообщение о новой ночи, если `isBloodMoonNight(night + 1)` — предупреждение и флаг.

Точные точки: закат ~12000, рассвет ~23000–24000. Использовать `lastProcessedDay` (номер игрового дня) чтобы не срабатывало дважды за ночь.

### MobSpawnHandler

Слушает `ServerLivingEntityEvents.AFTER_SPAWN` (или `MobFinalizeSpawnEvent` из Fabric API, если доступно):

- если сущность враждебная (`entity instanceof Monster` или `Enemy`) и это не босс:
  - `entity.getAttributeInstance(Attributes.MAX_HEALTH)` → базовое + `hpBonus(night)`
  - `entity.getAttributeInstance(Attributes.ATTACK_DAMAGE)` → базовое + `damageBonus(night)`
  - `entity.getAttributeInstance(Attributes.MOVEMENT_SPEED)` → базовое × `speedMultiplier(night)`
  - `entity.setHealth(entity.getMaxHealth())`
  - если `isEliteNight` и `random.nextDouble() < cfg.eliteChance` → пометить элитой (имя, броня/оружие, эффект).

Важно: модифицировать атрибуты **после** финализации спавна, чтобы не конфликтовать с ванильными и модовыми настройками.

### NightCommands

Регистрация через `CommandRegistrationCallback`:

```
/nightinfo          — всем
/nightreset         — permission level 2
/nightset <n>       — permission level 2
```

## 4. Поток данных

```
Закат (dayTime == 12000)
  └─ NightEventHandler: сообщение «Ночь N», предупреждение о кровавой
       └─ BloodMoonHandler: если N % 10 == 0 → bloodMoonActive = true

Спавн моба
  └─ MobSpawnHandler: читает state.night + config
       └─ DifficultyCurve → бонусы HP/урона/скорости
       └─ EliteMobHandler (если ночь кратна 5 и повезло)

Рассвет (dayTime == 0)
  └─ NightEventHandler: state.night++, bloodMoonActive = false, сохранение
```

## 5. Тестирование

- **Юнит-тесты** (JUnit) на `DifficultyCurve`: границы, потолки, кратные ночи.
- **GameTest** (Fabric GameTest API) — опционально для спавна мобов.
- **Ручной чек-лист** перед релизом:
  1. Новый мир → ночь 1, мобы обычные.
  2. `/nightset 10` → спавн элит, сообщение о кровавой.
  3. Перезапуск мира → счётчик сохранился.
  4. Смерть игрока → счётчик не сбросился.
  5. Мобы на 40-й ночи упираются в потолок.
  6. Мирный моб и босс не затронуты.

## 6. Сборка

```bash
./gradlew build        # jar в build/libs/nightfall-<version>.jar
./gradlew runClient    # dev-клиент
./gradlew runServer    # dev-сервер
```

Требуется JDK 25. Если в системе JDK 21 — установить 25 или прописать toolchain в `build.gradle`.

## 7. Риски и решения

| Риск | Решение |
|---|---|
| API 26.x отличается от привычного 1.21 | Сверять сигнатуры по исходникам Fabric API и decompile-клиенту; держать логику в чистых функциях |
| Мобы с уже изменёнными атрибутами (другие моды) | Складывать бонусы аддитивно, не перезаписывать базовые значения |
| Кровавая ночь ломает баланс на серверах | Конфиг-флаги, выключатели |
| Мод не нужен клиенту, но команда регистрируется на сервере | Команды работают и без клиентской части — проверить в мультиплеере |
| Спавн-лимиты и производительность | Не спавнить дополнительных мобов вручную в MVP; кровавая ночь — множитель к ванильному спавну |
