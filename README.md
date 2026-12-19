# ClassMath — Minecraft Java 1.20.1

ClassMath — небольшой Fabric-мод с игровым сценарием школьного пробника по математике.

Текущая версия разработки: **0.23.0**. Сборки доступны в [GitHub Releases](https://github.com/s1nkyy987653e3-sketch/classmath/releases).

## Запуск

Нужны Minecraft Java 1.20.1, Fabric Loader, Fabric API и Java 17. Создайте или откройте мир и запустите ClassMath через меню мода. В существующем сохранении новая планировка пересобирается при следующем входе в ClassMath; сохраните копию мира перед проверкой.

## Тестирование и статус

CI собирает JAR, но не запускает Minecraft-клиент. Поэтому геометрия и посадка персонажей должны быть проверены в игре и не считаются подтверждёнными только по успешной сборке. Подробности — в [`ROADMAP.md`](ROADMAP.md).

## Ресурсы и сборка

Генераторы пиксельных текстур и моделей:

```sh
python3 tools/generate_textures.py
python3 tools/generate_room_textures.py
python3 tools/generate_npc_skins.py
python3 tools/generate_furniture_models.py
gradle build
```

Для локальной сборки требуется Gradle 8.7 и Java 17. В релизах прикрепляется файл `classmath-classroom-<версия>.jar`.
