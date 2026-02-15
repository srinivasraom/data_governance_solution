import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import VisitList from '../components/VisitList';
import VisitForm from '../components/VisitForm';
import Pagination from '../components/Pagination';
import { visitService } from '../services/visitService';
import { patientService } from '../services/patientService';
import { getErrorMessage } from '../services/api';
import type { VisitSearchResponse, VisitCreateRequest } from '../types/visit';
import type { Patient } from '../types/patient';

const PatientVisitsPage: React.FC = () => {
  const { patientId } = useParams<{ patientId: string }>();
  const navigate = useNavigate();

  const [patient, setPatient] = useState<Patient | null>(null);
  const [visitsData, setVisitsData] = useState<VisitSearchResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isCreating, setIsCreating] = useState(false);
  const [showForm, setShowForm] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const [currentPage, setCurrentPage] = useState(0);

  useEffect(() => {
    const fetchData = async () => {
      if (!patientId) return;

      setIsLoading(true);
      setError(null);

      try {
        const [patientData, visitsResponse] = await Promise.all([
          patientService.getById(patientId),
          visitService.getByPatientId(patientId, currentPage),
        ]);
        setPatient(patientData);
        setVisitsData(visitsResponse);
      } catch (err) {
        setError(getErrorMessage(err));
      } finally {
        setIsLoading(false);
      }
    };

    fetchData();
  }, [patientId, currentPage]);

  const handleCreateVisit = async (data: VisitCreateRequest) => {
    setIsCreating(true);
    setError(null);
    setSuccessMessage(null);

    try {
      await visitService.create(data);
      setSuccessMessage('Visit recorded successfully.');
      setShowForm(false);

      // Refresh visits list
      if (patientId) {
        const visitsResponse = await visitService.getByPatientId(patientId, 0);
        setVisitsData(visitsResponse);
        setCurrentPage(0);
      }
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setIsCreating(false);
    }
  };

  if (isLoading && !visitsData) {
    return (
      <div className="flex justify-center items-center min-h-screen">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary-600"></div>
      </div>
    );
  }

  return (
    <div className="max-w-7xl mx-auto py-8 px-4 sm:px-6 lg:px-8">
      <div className="mb-6">
        <button
          onClick={() => navigate(`/patients/${patientId}`)}
          className="text-sm text-primary-600 hover:text-primary-700"
        >
          &larr; Back to patient details
        </button>
      </div>

      {patient && (
        <div className="bg-white shadow rounded-lg p-6 mb-8">
          <div className="flex justify-between items-start">
            <div>
              <h1 className="text-2xl font-bold text-gray-900">Visit History</h1>
              <p className="mt-1 text-lg text-gray-600">{patient.fullName}</p>
              <p className="text-sm text-gray-500">Patient ID: {patient.patientId}</p>
            </div>
            <button
              onClick={() => setShowForm(!showForm)}
              className="inline-flex items-center px-4 py-2 border border-transparent shadow-sm text-sm font-medium rounded-md text-white bg-primary-600 hover:bg-primary-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-primary-500"
            >
              {showForm ? 'Cancel' : 'Record New Visit'}
            </button>
          </div>
        </div>
      )}

      {successMessage && (
        <div className="mb-6 rounded-md bg-green-50 p-4">
          <div className="flex">
            <div className="flex-shrink-0">
              <svg
                className="h-5 w-5 text-green-400"
                xmlns="http://www.w3.org/2000/svg"
                viewBox="0 0 20 20"
                fill="currentColor"
              >
                <path
                  fillRule="evenodd"
                  d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.857-9.809a.75.75 0 00-1.214-.882l-3.483 4.79-1.88-1.88a.75.75 0 10-1.06 1.061l2.5 2.5a.75.75 0 001.137-.089l4-5.5z"
                  clipRule="evenodd"
                />
              </svg>
            </div>
            <div className="ml-3">
              <p className="text-sm text-green-700">{successMessage}</p>
            </div>
          </div>
        </div>
      )}

      {error && (
        <div className="mb-6 rounded-md bg-red-50 p-4">
          <div className="text-sm text-red-700">{error}</div>
        </div>
      )}

      {showForm && patient && (
        <div className="bg-white shadow rounded-lg p-6 mb-8">
          <h2 className="text-lg font-medium text-gray-900 mb-4">Record New Visit</h2>
          <VisitForm
            onSubmit={handleCreateVisit}
            patientId={patient.id}
            patientName={patient.fullName}
            isLoading={isCreating}
          />
        </div>
      )}

      <div className="bg-white shadow rounded-lg overflow-hidden">
        <VisitList
          visits={visitsData?.content || []}
          isLoading={isLoading}
        />
        {visitsData && (
          <Pagination
            currentPage={visitsData.page}
            totalPages={visitsData.totalPages}
            totalElements={visitsData.totalElements}
            pageSize={visitsData.size}
            onPageChange={setCurrentPage}
          />
        )}
      </div>
    </div>
  );
};

export default PatientVisitsPage;
