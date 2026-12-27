import { useState } from 'react';
import { Alert, App, Form, Space, Typography } from 'antd';
import { describeError } from '../api/errors';
import { personApi } from '../api/personApi';
import type {
  PersonFormValues,
  SavedIdSource,
} from '../utils/personForm';
import { buildCreateDto } from '../utils/personForm';
import { PersonForm } from './PersonForm';

interface RegistrationPanelProps {
  onRememberId: (id: string, source: SavedIdSource) => void;
}

export function RegistrationPanel({ onRememberId }: RegistrationPanelProps) {
  const { message } = App.useApp();
  const [form] = Form.useForm<PersonFormValues>();
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [createdId, setCreatedId] = useState<string | null>(null);

  const handleSubmit = async (values: PersonFormValues) => {
    setSubmitting(true);
    setError(null);
    try {
      const response = await personApi.register(buildCreateDto(values));
      setCreatedId(response.id);
      onRememberId(response.id, 'registration');
      form.resetFields();
      message.success('Персона успешно зарегистрирована');
    } catch (requestError) {
      setError(describeError(requestError));
      message.error('Не удалось зарегистрировать персону');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Space direction="vertical" size="middle" className="full-width">
      {error && (
        <Alert
          type="error"
          showIcon
          closable
          message="Ошибка запроса"
          description={<span className="pre-line">{error}</span>}
          onClose={() => setError(null)}
        />
      )}

      {createdId && (
        <Alert
          type="success"
          showIcon
          closable
          message="Персона зарегистрирована"
          description={
            <>
              ID:{' '}
              <Typography.Text code copyable>
                {createdId}
              </Typography.Text>
            </>
          }
          onClose={() => setCreatedId(null)}
        />
      )}

      <PersonForm
        mode="create"
        form={form}
        submitting={submitting}
        submitLabel="Зарегистрировать"
        onSubmit={handleSubmit}
      />
    </Space>
  );
}
