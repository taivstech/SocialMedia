import React from 'react'
import Sidebar from '../components/layout/Sidebar.jsx'
import { Menu, X } from 'lucide-react';
import Loading from '../components/ui/Loading.jsx';
import { Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const Layout = () => {
  
    const [sidebarOpen, setSidebarOpen] = React.useState(false);
    const { user, isLoading } = useAuth(); 

    if (isLoading) {
        return <Loading />;
    }

    if (!user) {
        return <Loading />;
    }

    return (
        <div className='w-full flex h-screen overflow-hidden'>
            <Sidebar sidebarOpen={sidebarOpen} setSidebarOpen={setSidebarOpen}/>
            <div className='flex-1 bg-slate-50 h-screen overflow-y-auto'>
                <Outlet />
            </div>
            {
                sidebarOpen ? 
                <X 
                    className='absolute top-3 right-3 p-2 z-100 bg-white rounded-md shadow w-10 h-10 text-gray-600 sm:hidden cursor-pointer'
                    onClick={() => setSidebarOpen(false)}
                />
                : 
                <Menu 
                    className='absolute top-3 right-3 p-2 z-100 bg-white rounded-md shadow w-10 h-10 text-gray-600 sm:hidden cursor-pointer' 
                    onClick={() => setSidebarOpen(true)}
                />
            }
        </div>
    );
}

export default Layout