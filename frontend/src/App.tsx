import React from 'react';
import { Routes, Route } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { PolicyProvider } from './context/PolicyContext';
import ProtectedRoute from './components/ProtectedRoute';
import Layout from './components/Layout';
import SessionTimeoutWarning from './components/SessionTimeoutWarning';
import LoginPage from './pages/LoginPage';
import PatientRegistrationPage from './pages/PatientRegistrationPage';
import PatientSearchPage from './pages/PatientSearchPage';
import PatientDetailPage from './pages/PatientDetailPage';
import PatientVisitsPage from './pages/PatientVisitsPage';
import ComplianceDashboardPage from './pages/ComplianceDashboardPage';

const DashboardPage: React.FC = () => (
  <div className="max-w-7xl mx-auto py-8 px-4 sm:px-6 lg:px-8">
    <div className="mb-8">
      <h1 className="text-2xl font-bold text-gray-900">Dashboard</h1>
      <p className="mt-1 text-sm text-gray-500">
        Welcome to the Hospital Patient Registration System
      </p>
    </div>
    <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
      <a
        href="/patients/new"
        className="block p-6 bg-white rounded-lg shadow hover:shadow-md transition-shadow"
      >
        <div className="flex items-center">
          <div className="flex-shrink-0 bg-primary-100 rounded-lg p-3">
            <svg
              className="h-6 w-6 text-primary-600"
              xmlns="http://www.w3.org/2000/svg"
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M18 9v3m0 0v3m0-3h3m-3 0h-3m-2-5a4 4 0 11-8 0 4 4 0 018 0zM3 20a6 6 0 0112 0v1H3v-1z"
              />
            </svg>
          </div>
          <div className="ml-4">
            <h2 className="text-lg font-semibold text-gray-900">Register Patient</h2>
            <p className="mt-1 text-sm text-gray-500">Create a new patient record</p>
          </div>
        </div>
      </a>
      <a
        href="/patients"
        className="block p-6 bg-white rounded-lg shadow hover:shadow-md transition-shadow"
      >
        <div className="flex items-center">
          <div className="flex-shrink-0 bg-blue-100 rounded-lg p-3">
            <svg
              className="h-6 w-6 text-blue-600"
              xmlns="http://www.w3.org/2000/svg"
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"
              />
            </svg>
          </div>
          <div className="ml-4">
            <h2 className="text-lg font-semibold text-gray-900">Search Patients</h2>
            <p className="mt-1 text-sm text-gray-500">Find existing patient records</p>
          </div>
        </div>
      </a>
      <a
        href="/patients"
        className="block p-6 bg-white rounded-lg shadow hover:shadow-md transition-shadow"
      >
        <div className="flex items-center">
          <div className="flex-shrink-0 bg-green-100 rounded-lg p-3">
            <svg
              className="h-6 w-6 text-green-600"
              xmlns="http://www.w3.org/2000/svg"
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2"
              />
            </svg>
          </div>
          <div className="ml-4">
            <h2 className="text-lg font-semibold text-gray-900">Patient Records</h2>
            <p className="mt-1 text-sm text-gray-500">View and manage all patients</p>
          </div>
        </div>
      </a>
    </div>
  </div>
);

const NotFoundPage: React.FC = () => (
  <div className="flex items-center justify-center min-h-screen">
    <div className="text-center">
      <h1 className="text-4xl font-bold text-gray-900">404</h1>
      <p className="mt-2 text-gray-600">Page not found</p>
      <a href="/" className="mt-4 inline-block text-primary-600 hover:text-primary-700">
        Go back home
      </a>
    </div>
  </div>
);

const ProtectedLayout: React.FC<{ children: React.ReactNode }> = ({ children }) => (
  <Layout>{children}</Layout>
);

const App: React.FC = () => {
  return (
    <AuthProvider>
      <PolicyProvider>
        <SessionTimeoutWarning />
        <div className="min-h-screen bg-gray-50">
          <Routes>
            {/* Public routes */}
            <Route path="/login" element={<LoginPage />} />

            {/* Protected routes with layout */}
            <Route
              path="/"
              element={
                <ProtectedRoute>
                  <ProtectedLayout>
                    <DashboardPage />
                  </ProtectedLayout>
                </ProtectedRoute>
              }
            />

            {/* Patient routes */}
            <Route
              path="/patients"
              element={
                <ProtectedRoute>
                  <ProtectedLayout>
                    <PatientSearchPage />
                  </ProtectedLayout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/patients/new"
              element={
                <ProtectedRoute>
                  <ProtectedLayout>
                    <PatientRegistrationPage />
                  </ProtectedLayout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/patients/:id"
              element={
                <ProtectedRoute>
                  <ProtectedLayout>
                    <PatientDetailPage />
                  </ProtectedLayout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/patients/:patientId/visits"
              element={
                <ProtectedRoute>
                  <ProtectedLayout>
                    <PatientVisitsPage />
                  </ProtectedLayout>
                </ProtectedRoute>
              }
            />

            {/* Admin routes */}
            <Route
              path="/compliance"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <ProtectedLayout>
                    <ComplianceDashboardPage />
                  </ProtectedLayout>
                </ProtectedRoute>
              }
            />

            {/* Catch-all */}
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </div>
      </PolicyProvider>
    </AuthProvider>
  );
};

export default App;
