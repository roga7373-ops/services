# Решения по контракту Person Service

Дата фиксации: 2026-12-26.

## Контекст

В сервис `person-service` добавляется поле возраста и ужесточается валидация адреса.
Контракт описан в `open-api/person-open-api.yaml`; DTO генерируются OpenAPI Generator.

## Принятые решения

1. **Обязательные поля `AddressWriteDto`**
   - Поля `address`, `zip_code`, `city`, `country_code` обязательны и непусты
     (`required` + `minLength: 1`).
   - Пустое значение или отсутствие любого из этих полей возвращает `400 Bad Request`.

2. **Разделение контрактов создания и обновления**
   - `POST /v1/persons` использует `IndividualWriteDto`: поле `address` обязательно.
   - `PUT /v1/persons/{id}` использует `IndividualUpdateDto`: поле `address` необязательно.
     Если `address` не передан, существующий адрес не изменяется.
     Если `address` передан, все четыре поля `AddressWriteDto` обязательны.

3. **Возраст (`age`)**
   - Необязательное поле типа `integer` (`int32`) в `IndividualWriteDto`,
     `IndividualUpdateDto` и `IndividualDto`.
   - Допустимый диапазон при наличии значения: `0..150`.
   - Возраст хранится в сущности `User` (таблица `person.users`, история —
     `person_history.users_history`; миграция `V5__move_individual_age_to_users.sql`
     переносит поле из `person.individuals`, созданное в `V4__add_individual_age.sql`).
     В `Individual` возраст не хранится: там остаются только уникальные данные клиента.
   - Возраст маппится при создании/обновлении и возвращается в ответах.
   - Если при обновлении `age` не передан, существующее значение сохраняется.

4. **Валидация и формат ошибок**
   - В контроллере и сущностях используются аннотации `jakarta.validation.*`.
   - Ошибки валидации запроса обрабатывает `GlobalExceptionHandler` (уже импортируется
     через `LocalExceptionHandler`): статус `400`, тело `ErrorResponseDto` с `fieldErrors`.
   - Отдельный обработчик валидации в `LocalExceptionHandler` не добавляется.
   - В переопределяющих методах контроллера не дублируются ограничения параметров
     сгенерированного `PersonApi` (например, `List<@Email String>` у `findAllByEmail`):
     иначе Hibernate Validator падает с `HV000151` при method validation.

5. **Тесты**
   - Валидация проверяется модульными standalone MockMvc-тестами реального контроллера
     с `LocalExceptionHandler` и `GlobalExceptionHandler`, без БД и security.
   - Проверяются все обязательные поля `IndividualWriteDto`, `IndividualUpdateDto`
     и вложенного `AddressWriteDto`, необязательность `age`/`address` при обновлении,
     диапазон `age`, а также что сервис не вызывается при ошибке валидации.
   - Мапперы покрыты модульными тестами сохранения адреса при обновлении без `address`
     и маппинга `age` в `User` (создание, обновление, ответ).

6. **Границы изменений**
   - Изменения выполняются только в `person-service`; копии контракта в `api-gateway`
     не синхронизируются.

## Последствия

- Клиенты `POST /v1/persons` обязаны передавать полный адрес.
- Клиенты `PUT /v1/persons/{id}` могут не передавать `address`; при передаче адрес
  должен быть полным.
- Существующие значения `age` переносятся из `person.individuals` в `person.users`;
  для записей без возраста `age` остаётся `NULL`. Миграция обратно совместима.
