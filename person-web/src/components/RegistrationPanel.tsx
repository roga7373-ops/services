import { useState } from 'react';
import { Alert, App, Form, Space, Typography } from 'antd';
import { describeError } from '../api/errors';
import { personApi } from '../api/personApi';
import type { PersonFormValues } from '../utils/personForm';
import { buildCreateDto } from '../utils/personForm';
import type { SavedIdSource } from '../utils/savedIds';
import { PersonForm } from './PersonForm';
import { RequestErrorAlert } from './RequestErrorAlert';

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
    setCreatedId(null);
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
      <RequestErrorAlert error={error} onClose={() => setError(null)} />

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
