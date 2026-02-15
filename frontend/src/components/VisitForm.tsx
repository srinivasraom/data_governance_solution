import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import type { VisitCreateRequest } from '../types/visit';

const visitSchema = z.object({
  patientId: z.string().min(1, 'Patient is required'),
  doctorId: z.string().optional(),
  visitDate: z.string().min(1, 'Visit date is required'),
  visitType: z.string().max(50).optional(),
  chiefComplaint: z.string().max(1000).optional(),
  diagnosis: z.string().max(2000).optional(),
  notes: z.string().max(5000).optional(),
  isEmergency: z.boolean().optional(),
  emergencyJustification: z.string().max(1000).optional(),
}).refine(
  (data) => {
    if (data.isEmergency && (!data.emergencyJustification || data.emergencyJustification.trim() === '')) {
      return false;
    }
    return true;
  },
  {
    message: 'Emergency justification is required for emergency visits',
    path: ['emergencyJustification'],
  }
);

type VisitFormData = z.infer<typeof visitSchema>;

interface VisitFormProps {
  onSubmit: (data: VisitCreateRequest) => Promise<void>;
  initialValues?: Partial<VisitCreateRequest>;
  patientId?: string;
  patientName?: string;
  isLoading?: boolean;
  submitLabel?: string;
}

const VISIT_TYPES = [
  'ROUTINE',
  'FOLLOW_UP',
  'EMERGENCY',
  'CONSULTATION',
  'PROCEDURE',
  'LAB_WORK',
  'IMAGING',
  'OTHER',
];

const VisitForm: React.FC<VisitFormProps> = ({
  onSubmit,
  initialValues,
  patientId,
  patientName,
  isLoading = false,
  submitLabel = 'Record Visit',
}) => {
  const [showEmergencyFields, setShowEmergencyFields] = useState(
    initialValues?.isEmergency || false
  );

  const {
    register,
    handleSubmit,
    watch,
    formState: { errors },
  } = useForm<VisitFormData>({
    resolver: zodResolver(visitSchema),
    defaultValues: {
      ...initialValues,
      patientId: patientId || initialValues?.patientId || '',
      visitDate: initialValues?.visitDate || new Date().toISOString().slice(0, 16),
    },
  });

  const isEmergency = watch('isEmergency');

  React.useEffect(() => {
    setShowEmergencyFields(isEmergency || false);
  }, [isEmergency]);

  const handleFormSubmit = async (data: VisitFormData) => {
    const request: VisitCreateRequest = {
      ...data,
      doctorId: data.doctorId || undefined,
    };
    await onSubmit(request);
  };

  return (
    <form onSubmit={handleSubmit(handleFormSubmit)} className="space-y-6">
      {patientName && (
        <div className="bg-gray-50 rounded-lg p-4 mb-4">
          <p className="text-sm text-gray-600">Recording visit for:</p>
          <p className="text-lg font-medium text-gray-900">{patientName}</p>
          <input type="hidden" {...register('patientId')} />
        </div>
      )}

      {!patientId && (
        <div>
          <label htmlFor="patientId" className="block text-sm font-medium text-gray-700">
            Patient ID *
          </label>
          <input
            {...register('patientId')}
            type="text"
            id="patientId"
            className="mt-1 block w-full rounded-md border-gray-300 shadow-sm focus:border-primary-500 focus:ring-primary-500 sm:text-sm"
            placeholder="Enter patient ID"
          />
          {errors.patientId && (
            <p className="mt-1 text-sm text-red-600">{errors.patientId.message}</p>
          )}
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <div>
          <label htmlFor="visitDate" className="block text-sm font-medium text-gray-700">
            Visit Date & Time *
          </label>
          <input
            {...register('visitDate')}
            type="datetime-local"
            id="visitDate"
            className="mt-1 block w-full rounded-md border-gray-300 shadow-sm focus:border-primary-500 focus:ring-primary-500 sm:text-sm"
          />
          {errors.visitDate && (
            <p className="mt-1 text-sm text-red-600">{errors.visitDate.message}</p>
          )}
        </div>

        <div>
          <label htmlFor="visitType" className="block text-sm font-medium text-gray-700">
            Visit Type
          </label>
          <select
            {...register('visitType')}
            id="visitType"
            className="mt-1 block w-full rounded-md border-gray-300 shadow-sm focus:border-primary-500 focus:ring-primary-500 sm:text-sm"
          >
            <option value="">Select visit type</option>
            {VISIT_TYPES.map((type) => (
              <option key={type} value={type}>
                {type.replace('_', ' ')}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div>
        <label htmlFor="chiefComplaint" className="block text-sm font-medium text-gray-700">
          Chief Complaint
        </label>
        <textarea
          {...register('chiefComplaint')}
          id="chiefComplaint"
          rows={3}
          className="mt-1 block w-full rounded-md border-gray-300 shadow-sm focus:border-primary-500 focus:ring-primary-500 sm:text-sm"
          placeholder="Patient's primary reason for visit"
        />
        {errors.chiefComplaint && (
          <p className="mt-1 text-sm text-red-600">{errors.chiefComplaint.message}</p>
        )}
      </div>

      <div>
        <label htmlFor="diagnosis" className="block text-sm font-medium text-gray-700">
          Diagnosis
        </label>
        <textarea
          {...register('diagnosis')}
          id="diagnosis"
          rows={3}
          className="mt-1 block w-full rounded-md border-gray-300 shadow-sm focus:border-primary-500 focus:ring-primary-500 sm:text-sm"
          placeholder="Medical diagnosis"
        />
        {errors.diagnosis && (
          <p className="mt-1 text-sm text-red-600">{errors.diagnosis.message}</p>
        )}
      </div>

      <div>
        <label htmlFor="notes" className="block text-sm font-medium text-gray-700">
          Notes
        </label>
        <textarea
          {...register('notes')}
          id="notes"
          rows={4}
          className="mt-1 block w-full rounded-md border-gray-300 shadow-sm focus:border-primary-500 focus:ring-primary-500 sm:text-sm"
          placeholder="Additional visit notes"
        />
        {errors.notes && (
          <p className="mt-1 text-sm text-red-600">{errors.notes.message}</p>
        )}
      </div>

      <div className="border-t border-gray-200 pt-6">
        <div className="flex items-center">
          <input
            {...register('isEmergency')}
            type="checkbox"
            id="isEmergency"
            className="h-4 w-4 rounded border-gray-300 text-red-600 focus:ring-red-500"
          />
          <label htmlFor="isEmergency" className="ml-2 block text-sm font-medium text-gray-700">
            Emergency Access Override
          </label>
        </div>
        <p className="mt-1 text-sm text-gray-500">
          Check this box if this is an emergency situation requiring immediate access to patient records.
        </p>
      </div>

      {showEmergencyFields && (
        <div className="bg-red-50 rounded-lg p-4 border border-red-200">
          <div className="flex">
            <div className="flex-shrink-0">
              <svg
                className="h-5 w-5 text-red-400"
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
            <div className="ml-3 flex-1">
              <h3 className="text-sm font-medium text-red-800">Emergency Access Required</h3>
              <p className="mt-1 text-sm text-red-700">
                Emergency access will be logged and audited. Please provide justification.
              </p>
              <div className="mt-3">
                <label htmlFor="emergencyJustification" className="block text-sm font-medium text-red-800">
                  Justification *
                </label>
                <textarea
                  {...register('emergencyJustification')}
                  id="emergencyJustification"
                  rows={3}
                  className="mt-1 block w-full rounded-md border-red-300 shadow-sm focus:border-red-500 focus:ring-red-500 sm:text-sm"
                  placeholder="Explain the emergency situation requiring this access..."
                />
                {errors.emergencyJustification && (
                  <p className="mt-1 text-sm text-red-600">{errors.emergencyJustification.message}</p>
                )}
              </div>
            </div>
          </div>
        </div>
      )}

      <div className="flex justify-end">
        <button
          type="submit"
          disabled={isLoading}
          className="inline-flex justify-center py-2 px-4 border border-transparent shadow-sm text-sm font-medium rounded-md text-white bg-primary-600 hover:bg-primary-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-primary-500 disabled:opacity-50 disabled:cursor-not-allowed"
        >
          {isLoading ? 'Saving...' : submitLabel}
        </button>
      </div>
    </form>
  );
};

export default VisitForm;
