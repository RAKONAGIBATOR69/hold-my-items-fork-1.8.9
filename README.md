# Hold My Items - Reforged (Minecraft 1.8.9 Forge Port)

Порт мода **Hold My Items - Reforged** (`thesapling` / `bene2212`, MIT License) для **Minecraft 1.8.9 (Forge 11.15.1.2318)**.

## Структура репозитория

- `release/` — готовый скомпилированный мод (`.jar`), ZIP-архив с `.jar` и архив исходников
- `forge-1.8.9-port/` — полный исходный код и Gradle-проект (ForgeGradle 2.1 + Sponge Mixin 0.7.11)
- `.github/workflows/release-mod.yml` — автоматическая публикация файлов из `release/` в GitHub Releases

## Установка готового мода

1. Установите **Minecraft Forge 1.8.9-11.15.1.2318** (Java 8).
2. Скачайте `release/holdmyitems-reforged-1.8.9-2.0.0-1.8.9.jar` (или из вкладки **Releases**).
3. Поместите файл в папку `.minecraft/mods/`.

## Сборка из исходников (JDK 8 + Gradle 4.10.3)

```bash
cd forge-1.8.9-port
gradle setupCiWorkspace build
```
