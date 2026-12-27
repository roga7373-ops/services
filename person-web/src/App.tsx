import { useCallback, useState } from 'react';
import { Card, Layout, Space, Tabs, Typography } from 'antd';
import type { TabsProps } from 'antd';
import { ByIdPanel } from './components/ByIdPanel';
import { RegistrationPanel } from './components/RegistrationPanel';
import { SearchPanel } from './components/SearchPanel';
import { TokenStatusPanel } from './components/TokenStatusPanel';
import type { SavedIdEntry, SavedIdSource } from './utils/personForm';

const { Header, Content } = Layout;

export default function App() {
  const [savedIds, setSavedIds] = useState<SavedIdEntry[]>([]);

  const rememberId = useCallback((id: string, source: SavedIdSource) => {
    setSavedIds((previous) =>
      [
        { id, source, createdAt: Date.now() },
        ...previous.filter((entry) => entry.id !== id),
      ].slice(0, 10),
    );
  }, []);

  const tabItems: TabsProps['items'] = [
    {
      key: 'registration',
      label: 'Регистрация',
      children: <RegistrationPanel onRememberId={rememberId} />,
    },
    {
      key: 'search',
      label: 'Поиск',
      children: <SearchPanel />,
    },
    {
      key: 'by-id',
      label: 'По ID',
      children: (
        <ByIdPanel savedIds={savedIds} onRememberId={rememberId} />
      ),
    },
  ];

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Header className="app-header">
        <Typography.Title level={4} style={{ margin: 0 }}>
          Person Service
        </Typography.Title>
        <Typography.Text type="secondary" style={{ marginLeft: 12 }}>
          управление персонами
        </Typography.Text>
      </Header>
      <Content className="app-content">
        <Space direction="vertical" size="large" className="full-width">
          <TokenStatusPanel />
          <Card>
            <Tabs items={tabItems} />
          </Card>
        </Space>
      </Content>
    </Layout>
  );
}
