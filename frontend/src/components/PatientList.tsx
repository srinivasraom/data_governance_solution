import React from 'react';
import { useNavigate } from 'react-router-dom';
import { usePolicy } from '../hooks/usePolicy';
import type { PatientSummary } from '../types/patient';

interface PatientListProps {
  patients: PatientSummary[];
  isLoading?: boolean;
}

const PatientList: React.FC<PatientListProps> = ({ patients, isLoading = false }) => {
  const navigate = useNavigate();
  const { canViewField, maskField } = usePolicy();

  if (isLoading) {
    return (
      <div className="flex justify-center items-center py-12">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary-600"></div>
      </div>
    );
  }

  if (patients.length === 0) {
    return (
      <div className="text-center py-12">
        <svg
          className="mx-auto h-12 w-12 text-gray-400"
          fill="none"
          viewBox="0 0 24 24"
          stroke="currentColor"
        >
          <path
            strokeLinecap="round"
            strokeLinejoin="round"
            strokeWidth={2}
            d="M20 13V6a2 2 0 00-2-2H6a2 2 0 00-2 2v7m16 0v5a2 2 0 01-2 2H6a2 2 0 01-2-2v-5m16 0h-2.586a1 1 0 00-.707.293l-2.414 2.414a1 1 0 01-.707.293h-3.172a1 1 0 01-.707-.293l-2.414-2.414A1 1 0 006.586 13H4"
          />
        </svg>
        <h3 className="mt-2 text-sm font-medium text-gray-900">No patients found</h3>
        <p className="mt-1 text-sm text-gray-500">
          Try adjusting your search criteria or register a new patient.
        </p>
      </div>
    );
  }

  const displayField = (value: string | undefined, field: string): string => {
    if (!value) return '-';
    if (!canViewField('patients', field)) return maskField(value);
    return value;
  };

  return (
    <div className="overflow-hidden shadow ring-1 ring-black ring-opacity-5 rounded-lg">
      <table className="min-w-full divide-y divide-gray-300">
        <thead className="bg-gray-50">
          <tr>
            <th className="py-3.5 pl-4 pr-3 text-left text-sm font-semibold text-gray-900 sm:pl-6">
              Patient ID
            </th>
            <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
              Full Name
            </th>
            <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
              Date of Birth
            </th>
            <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
              Phone
            </th>
            <th className="relative py-3.5 pl-3 pr-4 sm:pr-6">
              <span className="sr-only">Actions</span>
            </th>
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-200 bg-white">
          {patients.map((patient) => (
            <tr
              key={patient.id}
              className="hover:bg-gray-50 cursor-pointer"
              onClick={() => navigate(`/patients/${patient.id}`)}
            >
              <td className="whitespace-nowrap py-4 pl-4 pr-3 text-sm font-medium text-gray-900 sm:pl-6">
                {patient.patientId}
              </td>
              <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                {displayField(patient.fullName, 'fullName')}
              </td>
              <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                {displayField(patient.dateOfBirth, 'dateOfBirth')}
              </td>
              <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                {displayField(patient.phone, 'phone')}
              </td>
              <td className="relative whitespace-nowrap py-4 pl-3 pr-4 text-right text-sm font-medium sm:pr-6">
                <button
                  onClick={(e) => {
                    e.stopPropagation();
                    navigate(`/patients/${patient.id}`);
                  }}
                  className="text-primary-600 hover:text-primary-900"
                >
                  View<span className="sr-only">, {patient.fullName}</span>
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
};

export default PatientList;
