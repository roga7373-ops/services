import { useEffect, useState } from 'react';
import { Alert, App, Button, Card, Space, Tag, Typography } from 'antd';
import { describeError } from '../api/errors';
import {
  forceRefreshToken,
  invalidateToken,
  isTokenExpired,
  maskToken,
} from '../token/tokenManager';
import { useTokenState } from '../token/useTokenState';

function formatRemaining(ms: number): string {
  const totalSeconds = Math.max(0, Math.ceil(ms / 1000));
  const hours = Math.floor(totalSeconds / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  const seconds = totalSeconds % 60;
  const mm = String(minutes).padStart(2, '0');
  const ss = String(seconds).padStart(2, '0');
  return hours > 0 ? `${hours}:${mm}:${ss}` : `${mm}:${ss}`;
}

export function TokenStatusPanel() {
  const { message } = App.useApp();
  const { token, isLoading, error } = useTokenState();
  const [now, setNow] = useState(() => Date.now());

  useEffect(() => {
    const timer = window.setInterval(() => {
      setNow(Date.now());
    }, 1000);
    return () => {
      window.clearInterval(timer);
    };
  }, []);

  const remainingMs = token ? token.expiresAt - now : 0;
  const isExpired = Boolean(token && remainingMs <= 0);
  const isExpiringSoon = Boolean(token && isTokenExpired(token, now));

  const handleGetToken = async () => {
    try {
      await forceRefreshToken();
      message.success('Технический токен получен');
    } catch {
      message.error('Не удалось получить технический токен');
    }
  };

  const handleResetToken = () => {
    invalidateToken();
    message.info('Технический токен сброшен');
  };

  let statusTag;
  if (isLoading) {
    statusTag = <Tag color="processing">Получение токена…</Tag>;
  } else if (!token) {
    statusTag = error ? (
      <Tag color="error">Токен не получен</Tag>
    ) : (
      <Tag>Токен не получен</Tag>
    );
  } else if (isExpired) {
    statusTag = <Tag color="error">Токен истёк</Tag>;
  } else if (isExpiringSoon) {
    statusTag = <Tag color="warning">Токен скоро истечёт</Tag>;
  } else {
    statusTag = <Tag color="success">Токен действителен</Tag>;
  }

  return (
    <Card
      size="small"
      title="Технический токен"
      extra={
        <Space wrap>
          <Button
            type="primary"
            onClick={() => void handleGetToken()}
            loading={isLoading}
          >
            Получить токен
          </Button>
          <Button
            onClick={handleResetToken}
            disabled={isLoading || (!token && !error)}
          >
            Сбросить
          </Button>
        </Space>
      }
    >
      <Space direction="vertical" size="small" className="full-width">
        <Space wrap size="middle">
          {statusTag}
          {token && (
            <>
              <Typography.Text>
                Токен:{' '}
                <Typography.Text code>{maskToken(token.accessToken)}</Typography.Text>
              </Typography.Text>
              <Typography.Text>
                {isExpired
                  ? 'Срок действия истёк'
                  : `До истечения: ${formatRemaining(remainingMs)}`}
              </Typography.Text>
            </>
          )}
        </Space>

        {!token && !isLoading && !error && (
          <Typography.Text type="secondary">
            Токен будет запрошен автоматически перед первым защищённым
            запросом.
          </Typography.Text>
        )}

        {error && (
          <Alert
            type="error"
            showIcon
            message="Не удалось получить технический токен"
            description={
              <span className="pre-line">{describeError(error)}</span>
            }
          />
        )}
      </Space>
    </Card>
  );
}
