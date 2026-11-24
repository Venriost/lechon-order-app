'use client';
import { useState } from 'react';
import Protected from '@/components/Protected';
import OrdersTab from '@/components/dash/OrdersTab';
import IdsTab from '@/components/dash/IdsTab';
import ProductsTab from '@/components/dash/ProductsTab';
import AccountsTab from '@/components/dash/AccountsTab';
import LogsTab from '@/components/dash/LogsTab';

// Staff see orders, delivery and ID screens only. Admins see everything. (The API enforces this too.)
const TABS = [
  { id: 'orders', label: 'Orders', admin: false, C: OrdersTab },
  { id: 'ids', label: 'ID review', admin: false, C: IdsTab },
  { id: 'products', label: 'Products', admin: true, C: ProductsTab },
  { id: 'accounts', label: 'Accounts', admin: true, C: AccountsTab },
  { id: 'logs', label: 'Activity logs', admin: true, C: LogsTab },
];

export default function Dashboard() {
  return <Protected roles={['staff', 'admin']}>{(profile) => <Tabs profile={profile} />}</Protected>;
}

function Tabs({ profile }) {
  const tabs = TABS.filter((t) => !t.admin || profile.role === 'admin');
  const [tab, setTab] = useState('orders');
  const Active = tabs.find((t) => t.id === tab).C;
  return (
    <>
      <h1>{profile.role === 'admin' ? 'Admin' : 'Staff'} dashboard</h1>
      <div className="tabs" role="tablist">
        {tabs.map((t) => <button key={t.id} role="tab" aria-selected={tab === t.id} onClick={() => setTab(t.id)}>{t.label}</button>)}
      </div>
      <Active profile={profile} />
    </>
  );
}
