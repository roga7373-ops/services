import { useState } from 'react';
import {
  Alert,
  App,
  Button,
  Form,
  Input,
  Space,
  Table,
  Typography,
} from 'antd';
import type { TableProps } from 'antd';
import { describeError } from '../api/errors';
import { personApi } from '../api/personApi';
import type { IndividualDto } from '../api/types';
import { formatAddress } from '../utils/personForm';
import { findInvalidEmails, parseEmails } from '../utils/validation';

interface SearchFormValues {
  emails: string;
}

export function SearchPanel() {
  const { message } = App.useApp();
  const [form] = Form.useForm<SearchFormValues>();
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [persons, setPersons] = useState<IndividualDto[] | null>(null);

  const validateEmails = async (_rule: unknown, value: string | undefined) => {
    const emails = parseEmails(value ?? '');
    if (emails.length === 0) {
      throw new Error('Укажите хотя бы один email');
    }

    const invalid = findInvalidEmails(emails);
    if (invalid.length > 0) {
      throw new Error(`Некорректные email: ${invalid.join(', ')}`);
    }
  };

  const handleSubmit = async (values: SearchFormValues) => {
    const emails = parseEmails(values.emails);
    setSubmitting(true);
    setError(null);
    try {
      const page = await personApi.searchByEmails(emails);
      setPersons(page.items ?? []);
    } catch (requestError) {
      setError(describeError(requestError));
      setPersons(null);
      message.error('Не удалось выполнить поиск');
    } finally {
      setSubmitting(false);
    }
  };

  const columns: TableProps<IndividualDto>['columns'] = [
    {
      title: 'ФИО',
      key: 'fullName',
      render: (_value, person) => `${person.lastName} ${person.firstName}`,
    },
    {
      title: 'Email',
      dataIndex: 'email',
      key: 'email',
    },
    {
      title: 'Телефон',
      dataIndex: 'phone_number',
      key: 'phone_number',
    },
    {
      title: 'Паспорт',
      dataIndex: 'passport_number',
      key: 'passport_number',
    },
    {
      title: 'Возраст',
      dataIndex: 'age',
      key: 'age',
      render: (age: number | undefined) => age ?? '—',
    },
    {
      title: 'Адрес',
      key: 'address',
      render: (_value, person) => formatAddress(person.address),
    },
  ];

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

      <Form form={form} layout="vertical" onFinish={handleSubmit}>
        <Form.Item
          label="Email (один или несколько)"
          name="emails"
          rules={[{ validator: validateEmails }]}
          extra="Несколько адресов разделяйте запятой, пробелом или переносом строки."
        >
          <Input.TextArea
            rows={2}
            placeholder="ivanov@example.com, petrova@example.com"
          />
        </Form.Item>
        <Form.Item>
          <Button type="primary" htmlType="submit" loading={submitting}>
            Найти
          </Button>
        </Form.Item>
      </Form>

      {persons !== null && (
        <>
          <Alert
            type="info"
            showIcon
            message="Результаты поиска доступны только для просмотра: API не возвращает идентификатор записи. Для действий по UUID используйте вкладку «По ID»."
          />
          <Typography.Text type="secondary">
            Найдено записей: {persons.length}
          </Typography.Text>
          <Table<IndividualDto>
            rowKey={(_record, index) => String(index ?? 0)}
            columns={columns}
            dataSource={persons}
            pagination={{ pageSize: 10, hideOnSinglePage: true }}
            scroll={{ x: 900 }}
            locale={{ emptyText: 'Ничего не найдено' }}
          />
        </>
      )}
    </Space>
  );
}
