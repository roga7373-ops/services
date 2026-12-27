import {
  Button,
  Col,
  Divider,
  Form,
  Input,
  InputNumber,
  Row,
  Typography,
} from 'antd';
import type { FormInstance } from 'antd';
import { getAddressValues } from '../utils/personForm';
import type { PersonFormValues } from '../utils/personForm';

interface PersonFormProps {
  mode: 'create' | 'update';
  form: FormInstance<PersonFormValues>;
  submitting: boolean;
  submitLabel: string;
  onSubmit: (values: PersonFormValues) => void | Promise<void>;
}

function requiredRule(message: string) {
  return [{ required: true, whitespace: true, message }];
}

export function PersonForm({
  mode,
  form,
  submitting,
  submitLabel,
  onSubmit,
}: PersonFormProps) {
  const validateUpdateAddress = async () => {
    const values = form.getFieldsValue();
    const address = getAddressValues(values);
    const filledCount = Object.values(address).filter(
      (value) => value.length > 0,
    ).length;

    if (filledCount === 0 || filledCount === 4) {
      return;
    }

    throw new Error('Заполните все поля адреса или оставьте все пустыми');
  };

  const validateAge = async (_rule: unknown, value: unknown) => {
    if (value === null || value === undefined || value === '') {
      return;
    }

    if (
      typeof value !== 'number' ||
      !Number.isInteger(value) ||
      value < 0 ||
      value > 150
    ) {
      throw new Error('Возраст должен быть целым числом от 0 до 150');
    }
  };

  const validateCountryCode = async (_rule: unknown, value: unknown) => {
    const code = typeof value === 'string' ? value.trim() : '';

    if (!code) {
      return;
    }

    if (!/^[A-Z]{3}$/.test(code)) {
      throw new Error('Укажите трёхбуквенный код страны, например RUS');
    }
  };

  const addressRules = (requiredMessage: string) =>
    mode === 'create'
      ? requiredRule(requiredMessage)
      : [{ validator: validateUpdateAddress }];

  const countryCodeRules = (requiredMessage: string) => [
    ...addressRules(requiredMessage),
    { validator: validateCountryCode },
  ];

  return (
    <Form
      form={form}
      layout="vertical"
      onFinish={onSubmit}
      autoComplete="off"
    >
      <Row gutter={16}>
        <Col xs={24} md={12}>
          <Form.Item
            label="Имя"
            name="firstName"
            rules={requiredRule('Укажите имя')}
          >
            <Input placeholder="Иван" />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Фамилия"
            name="lastName"
            rules={requiredRule('Укажите фамилию')}
          >
            <Input placeholder="Иванов" />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Email"
            name="email"
            rules={[
              { required: true, whitespace: true, message: 'Укажите email' },
              { type: 'email', message: 'Некорректный email' },
            ]}
          >
            <Input placeholder="ivanov@example.com" />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Телефон"
            name="phone_number"
            rules={requiredRule('Укажите телефон')}
          >
            <Input placeholder="+7 900 000-00-00" />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Номер паспорта"
            name="passport_number"
            rules={requiredRule('Укажите номер паспорта')}
          >
            <Input placeholder="1234 567890" />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Возраст"
            name="age"
            rules={[{ validator: validateAge }]}
            extra={
              mode === 'update'
                ? 'Необязательно. Оставьте пустым, чтобы не изменять возраст.'
                : 'Необязательно. От 0 до 150.'
            }
          >
            <InputNumber
              min={0}
              max={150}
              step={1}
              precision={0}
              className="full-width"
              placeholder="Например, 30"
            />
          </Form.Item>
        </Col>
      </Row>

      <Divider orientation="left" plain>
        Адрес
      </Divider>

      {mode === 'update' && (
        <Typography.Paragraph type="secondary">
          Адрес необязателен: оставьте все четыре поля пустыми, чтобы не
          изменять текущий адрес. Если заполнено хотя бы одно поле, заполните
          все.
        </Typography.Paragraph>
      )}

      <Row gutter={16}>
        <Col xs={24} md={12}>
          <Form.Item
            label="Адрес"
            name="address"
            rules={addressRules('Укажите адрес')}
          >
            <Input placeholder="ул. Ленина, д. 1, кв. 2" />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Почтовый индекс"
            name="zip_code"
            rules={addressRules('Укажите почтовый индекс')}
          >
            <Input placeholder="101000" />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Город"
            name="city"
            rules={addressRules('Укажите город')}
          >
            <Input placeholder="Москва" />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Код страны"
            name="country_code"
            rules={countryCodeRules('Укажите код страны')}
            extra="Трёхбуквенный код страны, например RUS"
          >
            <Input placeholder="RUS" />
          </Form.Item>
        </Col>
      </Row>

      <Form.Item>
        <Button type="primary" htmlType="submit" loading={submitting}>
          {submitLabel}
        </Button>
      </Form.Item>
    </Form>
  );
}
