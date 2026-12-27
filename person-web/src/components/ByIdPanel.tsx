import { useState } from 'react';
import {
  Alert,
  App,
  Button,
  Card,
  Descriptions,
  Form,
  Input,
  Modal,
  Select,
  Space,
  Typography,
} from 'antd';
import type { DescriptionsProps } from 'antd';
import { describeError } from '../api/errors';
import { personApi } from '../api/personApi';
import type { IndividualDto } from '../api/types';
import type { PersonFormValues } from '../utils/personForm';
import { buildUpdateDto, personToFormValues } from '../utils/personForm';
import { formatAddress, formatFullName } from '../utils/personDisplay';
import type { SavedIdEntry, SavedIdSource } from '../utils/savedIds';
import { isValidUuid } from '../utils/validation';
import { PersonForm } from './PersonForm';
import { RequestErrorAlert } from './RequestErrorAlert';

interface ByIdPanelProps {
  savedIds: SavedIdEntry[];
  onRememberId: (id: string, source: SavedIdSource) => void;
}

type DeleteAction = 'soft' | 'hard';

const sourceLabels: Record<SavedIdSource, string> = {
  registration: 'регистрация',
  update: 'обновление',
};

const deleteConfig: Record<
  DeleteAction,
  {
    request: (id: string) => Promise<void>;
    successMessage: string;
    modalTitle: string;
    okText: string;
  }
> = {
  soft: {
    request: (id) => personApi.delete(id),
    successMessage: 'Запись помечена как удалённая',
    modalTitle: 'Подтвердите удаление записи',
    okText: 'Удалить',
  },
  hard: {
    request: (id) => personApi.compensateRegistration(id),
    successMessage: 'Запись удалена безвозвратно',
    modalTitle: 'Безвозвратное удаление записи',
    okText: 'Удалить безвозвратно',
  },
};

export function ByIdPanel({ savedIds, onRememberId }: ByIdPanelProps) {
  const { message } = App.useApp();
  const [form] = Form.useForm<PersonFormValues>();
  const [idInput, setIdInput] = useState('');
  const [idError, setIdError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [loadedId, setLoadedId] = useState<string | null>(null);
  const [loaded, setLoaded] = useState<IndividualDto | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [updating, setUpdating] = useState(false);
  const [confirmAction, setConfirmAction] = useState<DeleteAction | null>(null);
  const [confirmLoading, setConfirmLoading] = useState(false);

  const loadById = async (rawId: string) => {
    const normalizedId = rawId.trim().toLowerCase();
    if (!normalizedId) {
      setIdError('Введите UUID');
      return;
    }
    if (!isValidUuid(normalizedId)) {
      setIdError('Введите корректный UUID');
      return;
    }

    setIdInput(normalizedId);
    setIdError(null);
    setLoading(true);
    setError(null);
    try {
      const person = await personApi.findById(normalizedId);
      setLoaded(person);
      setLoadedId(normalizedId);
      form.resetFields();
      form.setFieldsValue(personToFormValues(person));
    } catch (requestError) {
      setLoaded(null);
      setLoadedId(null);
      form.resetFields();
      setError(describeError(requestError));
      message.error('Не удалось загрузить персону');
    } finally {
      setLoading(false);
    }
  };

  const handleUpdate = async (values: PersonFormValues) => {
    if (!loadedId) {
      return;
    }

    const idToUpdate = loadedId;
    setUpdating(true);
    setError(null);
    try {
      await personApi.update(idToUpdate, buildUpdateDto(values));
      onRememberId(idToUpdate, 'update');
      message.success('Данные персоны обновлены');

      try {
        const person = await personApi.findById(idToUpdate);
        setLoaded(person);
        form.resetFields();
        form.setFieldsValue(personToFormValues(person));
      } catch {
        message.warning(
          'Данные обновлены, но не удалось повторно загрузить запись',
        );
      }
    } catch (requestError) {
      setError(describeError(requestError));
      message.error('Не удалось обновить персону');
    } finally {
      setUpdating(false);
    }
  };

  const handleConfirmDelete = async () => {
    const action = confirmAction;
    if (!action || !loadedId) {
      return;
    }

    const idToDelete = loadedId;
    setConfirmLoading(true);
    setError(null);
    try {
      await deleteConfig[action].request(idToDelete);
      message.success(deleteConfig[action].successMessage);
      setConfirmAction(null);
      setLoaded(null);
      setLoadedId(null);
      form.resetFields();
    } catch (requestError) {
      setConfirmAction(null);
      setError(describeError(requestError));
      message.error('Не удалось удалить запись');
    } finally {
      setConfirmLoading(false);
    }
  };

  const descriptionItems: DescriptionsProps['items'] = loaded
    ? [
        {
          key: 'fullName',
          label: 'ФИО',
          children: formatFullName(loaded),
        },
        { key: 'email', label: 'Email', children: loaded.email },
        {
          key: 'phone',
          label: 'Телефон',
          children: loaded.phone_number,
        },
        {
          key: 'passport',
          label: 'Паспорт',
          children: loaded.passport_number,
        },
        {
          key: 'age',
          label: 'Возраст',
          children: loaded.age ?? '—',
        },
        {
          key: 'address',
          label: 'Адрес',
          children: formatAddress(loaded.address),
          span: 2,
        },
      ]
    : [];

  const savedIdOptions = savedIds.map((entry) => ({
    value: entry.id,
    label: `${entry.id} (${sourceLabels[entry.source]})`,
  }));
  const selectedSavedId = savedIds.some((entry) => entry.id === idInput)
    ? idInput
    : undefined;

  return (
    <Space direction="vertical" size="middle" className="full-width">
      <RequestErrorAlert error={error} onClose={() => setError(null)} />

      <Typography.Paragraph type="secondary" style={{ marginBottom: 0 }}>
        Введите UUID персоны, чтобы загрузить, изменить или удалить запись.
        Идентификаторы, полученные при регистрации и обновлении, доступны для
        быстрой подстановки.
      </Typography.Paragraph>

      <Space wrap align="start">
        <div>
          <Input
            value={idInput}
            onChange={(event) => {
              setIdInput(event.target.value);
              if (idError) {
                setIdError(null);
              }
            }}
            onPressEnter={() => void loadById(idInput)}
            placeholder="UUID персоны"
            style={{ width: 360 }}
            status={idError ? 'error' : undefined}
            allowClear
          />
          {idError && (
            <Typography.Text type="danger">{idError}</Typography.Text>
          )}
        </div>
        <Button
          type="primary"
          loading={loading}
          onClick={() => void loadById(idInput)}
        >
          Загрузить
        </Button>
        {savedIdOptions.length > 0 && (
          <Select
            value={selectedSavedId}
            options={savedIdOptions}
            placeholder="Сохранённые ID"
            style={{ minWidth: 320 }}
            onChange={(value: string) => {
              setIdInput(value);
              setIdError(null);
              void loadById(value);
            }}
          />
        )}
      </Space>

      {loaded && loadedId && (
        <>
          <Card size="small" title="Данные персоны">
            <Descriptions
              bordered
              size="small"
              column={{ xs: 1, sm: 2 }}
              items={descriptionItems}
            />
          </Card>

          <Card size="small" title="Редактирование">
            <PersonForm
              mode="update"
              form={form}
              submitting={updating}
              submitLabel="Сохранить изменения"
              onSubmit={handleUpdate}
            />
          </Card>

          <Card size="small" title="Удаление">
            <Space direction="vertical" size="small" className="full-width">
              <Typography.Text type="secondary">
                Мягкое удаление помечает запись как удалённую. Безвозвратное
                удаление (compensate-registration) удаляет запись навсегда.
              </Typography.Text>
              <Space wrap>
                <Button danger onClick={() => setConfirmAction('soft')}>
                  Удалить (мягко)
                </Button>
                <Button
                  danger
                  type="primary"
                  onClick={() => setConfirmAction('hard')}
                >
                  Удалить безвозвратно
                </Button>
              </Space>
            </Space>
          </Card>
        </>
      )}

      <Modal
        open={confirmAction !== null}
        title={
          confirmAction ? deleteConfig[confirmAction].modalTitle : undefined
        }
        okText={confirmAction ? deleteConfig[confirmAction].okText : undefined}
        cancelText="Отмена"
        okButtonProps={{ danger: true }}
        confirmLoading={confirmLoading}
        onOk={() => void handleConfirmDelete()}
        onCancel={() => {
          if (!confirmLoading) {
            setConfirmAction(null);
          }
        }}
      >
        {confirmAction === 'hard' ? (
          <Alert
            type="warning"
            showIcon
            message="Внимание: действие необратимо"
            description={
              <>
                Запись с ID{' '}
                <Typography.Text code>{loadedId}</Typography.Text> будет
                удалена безвозвратно (compensating-registration). Восстановить
                данные будет невозможно.
              </>
            }
          />
        ) : (
          <Typography.Paragraph>
            Запись с ID{' '}
            <Typography.Text code>{loadedId}</Typography.Text> будет помечена
            как удалённая (мягкое удаление). Продолжить?
          </Typography.Paragraph>
        )}
      </Modal>
    </Space>
  );
}
