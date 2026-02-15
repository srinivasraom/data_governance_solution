import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import PatientForm from '../components/PatientForm';
import SuccessNotification from '../components/SuccessNotification';
import { patientService, isDuplicateWarning } from '../services/patientService';
import { getErrorMessage } from '../services/api';
import type { PatientCreateRequest, Patient, DuplicateWarningResponse } from '../types/patient';

const PatientRegistrationPage: React.FC = () => {
  const navigate = useNavigate();
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [createdPatient, setCreatedPatient] = useState<Patient | null>(null);
  const [duplicateWarning, setDuplicateWarning] = useState<DuplicateWarningResponse | null>(null);
  const [pendingRequest, setPendingRequest] = useState<PatientCreateRequest | null>(null);

  const handleSubmit = async (data: PatientCreateRequest) => {
    setIsLoading(true);
    setError(null);
    setDuplicateWarning(null);

    try {
      const response = await patientService.create(data);

      if (isDuplicateWarning(response)) {
        setDuplicateWarning(response);
        setPendingRequest(data);
      } else {
        setCreatedPatient(response);
      }
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setIsLoading(false);
    }
  };

  const handleForceCreate = async () => {
    if (!pendingRequest) return;

    setIsLoading(true);
    setError(null);

    try {
      const response = await patientService.create(pendingRequest, true);
      if (!isDuplicateWarning(response)) {
        setCreatedPatient(response);
        setDuplicateWarning(null);
        setPendingRequest(null);
      }
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setIsLoading(false);
    }
  };

  const handleCancelDuplicate = () => {
    setDuplicateWarning(null);
    setPendingRequest(null);
  };

  const handleNewRegistration = () => {
    setCreatedPatient(null);
    setError(null);
  };

  if (createdPatient) {
    return (
      <div className="max-w-3xl mx-auto py-8 px-4">
        <SuccessNotification
          title="Patient Registered Successfully!"
          message={`${createdPatient.fullName} has been registered in the system.`}
          patientId={createdPatient.patientId}
          actions={
            <div className="flex space-x-4">
              <button
                type="button"
                onClick={() => navigate(`/patients/${createdPatient.id}`)}
                className="text-sm font-medium text-green-800 hover:text-green-900"
              >
                View Patient Details
              </button>
              <button
                type="button"
                onClick={handleNewRegistration}
                className="text-sm font-medium text-green-800 hover:text-green-900"
              >
                Register Another Patient
              </button>
            </div>
          }
        />
      </div>
    );
  }

  return (
    <div className="max-w-3xl mx-auto py-8 px-4">
      <div className="mb-8">
        <h1 className="text-2xl font-bold text-gray-900">Register New Patient</h1>
        <p className="mt-1 text-sm text-gray-500">
          Enter the patient's information to create a new record.
        </p>
      </div>

      {error && (
        <div className="mb-6 rounded-md bg-red-50 p-4">
          <div className="text-sm text-red-700">{error}</div>
        </div>
      )}

      {duplicateWarning && (
        <div className="mb-6 rounded-md bg-yellow-50 p-4">
          <div className="flex">
            <div className="flex-shrink-0">
              <svg
                className="h-5 w-5 text-yellow-400"
                xmlns="http://www.w3.org/2000/svg"
                viewBox="0 0 20 20"
                fill="currentColor"
              >
                <path
                  fillRule="evenodd"
                  d="M8.257 3.099c.765-1.36 2.722-1.36 3.486 0l5.58 9.92c.75 1.334-.213 2.98-1.742 2.98H4.42c-1.53 0-2.493-1.646-1.743-2.98l5.58-9.92zM11 13a1 1 0 11-2 0 1 1 0 012 0zm-1-8a1 1 0 00-1 1v3a1 1 0 002 0V6a1 1 0 00-1-1z"
                  clipRule="evenodd"
                />
              </svg>
            </div>
            <div className="ml-3">
              <h3 className="text-sm font-medium text-yellow-800">{duplicateWarning.warning}</h3>
              <div className="mt-2 text-sm text-yellow-700">
                <p>The following existing patient(s) may be duplicates:</p>
                <ul className="mt-2 list-disc list-inside">
                  {duplicateWarning.potentialDuplicates.map((patient) => (
                    <li key={patient.id}>
                      {patient.fullName} - {patient.patientId} (DOB: {patient.dateOfBirth})
                    </li>
                  ))}
                </ul>
              </div>
              <div className="mt-4 flex space-x-4">
                <button
                  type="button"
                  onClick={handleForceCreate}
                  disabled={isLoading}
                  className="text-sm font-medium text-yellow-800 hover:text-yellow-900"
                >
                  Create Anyway
                </button>
                <button
                  type="button"
                  onClick={handleCancelDuplicate}
                  className="text-sm font-medium text-yellow-800 hover:text-yellow-900"
                >
                  Cancel
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      <div className="bg-white shadow rounded-lg p-6">
        <PatientForm onSubmit={handleSubmit} isLoading={isLoading} />
      </div>
    </div>
  );
};

export default PatientRegistrationPage;
