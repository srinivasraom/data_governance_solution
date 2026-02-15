import React from 'react';
import { useNavigate } from 'react-router-dom';
import type { Visit } from '../types/visit';

interface VisitListProps {
  visits: Visit[];
  isLoading?: boolean;
  showPatientName?: boolean;
}

const VisitList: React.FC<VisitListProps> = ({
  visits,
  isLoading = false,
  showPatientName = false,
}) => {
  const navigate = useNavigate();

  if (isLoading) {
    return (
      <div className="flex justify-center items-center py-12">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary-600"></div>
      </div>
    );
  }

  if (visits.length === 0) {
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
            d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2"
          />
        </svg>
        <h3 className="mt-2 text-sm font-medium text-gray-900">No visits found</h3>
        <p className="mt-1 text-sm text-gray-500">
          No visit records available.
        </p>
      </div>
    );
  }

  const formatDate = (dateString: string) => {
    return new Date(dateString).toLocaleString();
  };

  return (
    <div className="overflow-hidden shadow ring-1 ring-black ring-opacity-5 rounded-lg">
      <table className="min-w-full divide-y divide-gray-300">
        <thead className="bg-gray-50">
          <tr>
            <th className="py-3.5 pl-4 pr-3 text-left text-sm font-semibold text-gray-900 sm:pl-6">
              Visit ID
            </th>
            {showPatientName && (
              <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
                Patient
              </th>
            )}
            <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
              Date
            </th>
            <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
              Type
            </th>
            <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
              Chief Complaint
            </th>
            <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
              Status
            </th>
            <th className="relative py-3.5 pl-3 pr-4 sm:pr-6">
              <span className="sr-only">Actions</span>
            </th>
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-200 bg-white">
          {visits.map((visit) => (
            <tr
              key={visit.id}
              className="hover:bg-gray-50 cursor-pointer"
              onClick={() => navigate(`/visits/${visit.id}`)}
            >
              <td className="whitespace-nowrap py-4 pl-4 pr-3 text-sm font-medium text-gray-900 sm:pl-6">
                {visit.visitId}
              </td>
              {showPatientName && (
                <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                  {visit.patientName}
                </td>
              )}
              <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                {formatDate(visit.visitDate)}
              </td>
              <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                {visit.visitType ? visit.visitType.replace('_', ' ') : '-'}
              </td>
              <td className="px-3 py-4 text-sm text-gray-500 max-w-xs truncate">
                {visit.chiefComplaint || '-'}
              </td>
              <td className="whitespace-nowrap px-3 py-4 text-sm">
                {visit.isEmergency ? (
                  <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-red-100 text-red-800">
                    Emergency
                  </span>
                ) : (
                  <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-green-100 text-green-800">
                    Standard
                  </span>
                )}
              </td>
              <td className="relative whitespace-nowrap py-4 pl-3 pr-4 text-right text-sm font-medium sm:pr-6">
                <button
                  onClick={(e) => {
                    e.stopPropagation();
                    navigate(`/visits/${visit.id}`);
                  }}
                  className="text-primary-600 hover:text-primary-900"
                >
                  View<span className="sr-only">, {visit.visitId}</span>
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
};

export default VisitList;
