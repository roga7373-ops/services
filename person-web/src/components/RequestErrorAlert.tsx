import { Alert } from 'antd';

interface RequestErrorAlertProps {
  error: string | null;
  onClose: () => void;
}

export function RequestErrorAlert({ error, onClose }: RequestErrorAlertProps) {
  if (!error) {
    return null;
  }

  return (
    <Alert
      type="error"
      showIcon
      closable
      message="Ошибка запроса"
      description={<span className="pre-line">{error}</span>}
      onClose={onClose}
    />
  );
}
